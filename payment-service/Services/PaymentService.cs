using PaymentService.DTOs;
using PaymentService.Models;
using PaymentService.Repositories;
using Polly;
using Polly.CircuitBreaker;

namespace PaymentService.Services;

public class PaymentService : IPaymentService
{
    private readonly IPaymentRepository _paymentRepo;
    private readonly IRefundRepository _refundRepo;
    private readonly IGatewayService _gateway;
    private readonly ILogger<PaymentService> _logger;
    private readonly AsyncPolicy<GatewayResult> _policy;

    public PaymentService(
        IPaymentRepository paymentRepo,
        IRefundRepository refundRepo,
        IGatewayService gateway,
        ILogger<PaymentService> logger)
    {
        _paymentRepo = paymentRepo;
        _refundRepo = refundRepo;
        _gateway = gateway;
        _logger = logger;

        // Retry with exponential backoff, then circuit breaker wrapping it
        var retry = Policy<GatewayResult>
            .HandleResult(r => !r.Success)
            .WaitAndRetryAsync(
                retryCount: 3,
                sleepDurationProvider: attempt => TimeSpan.FromSeconds(Math.Pow(2, attempt)),
                onRetry: (outcome, delay, attempt, _) =>
                    logger.LogWarning("Gateway retry {Attempt} after {Delay}ms: {Err}", attempt, delay.TotalMilliseconds, outcome.Result?.ErrorMessage));

        var cb = Policy<GatewayResult>
            .HandleResult(r => !r.Success)
            .CircuitBreakerAsync(
                handledEventsAllowedBeforeBreaking: 5,
                durationOfBreak: TimeSpan.FromSeconds(30),
                onBreak: (_, ts) => logger.LogError("Gateway circuit OPEN for {Duration}s", ts.TotalSeconds),
                onReset: () => logger.LogInformation("Gateway circuit CLOSED"),
                onHalfOpen: () => logger.LogInformation("Gateway circuit HALF-OPEN"));

        _policy = cb.WrapAsync(retry);
    }

    public async Task<PaymentResponse> ProcessPaymentAsync(CreatePaymentRequest request, string idempotencyKey)
    {
        // Idempotency check: return stored result if key already exists
        var existing = await _paymentRepo.GetByIdempotencyKeyAsync(idempotencyKey);
        if (existing is not null)
        {
            _logger.LogInformation("Idempotent payment hit for key {Key}, orderId={OrderId}", idempotencyKey, existing.OrderId);
            return MapToResponse(existing);
        }

        var payment = new Payment
        {
            Id = Guid.NewGuid(),
            OrderId = request.OrderId,
            CustomerId = request.CustomerId,
            Amount = request.Amount,
            IdempotencyKey = idempotencyKey,
            Status = PaymentStatus.Pending,
            CreatedAt = DateTime.UtcNow,
            UpdatedAt = DateTime.UtcNow
        };

        await _paymentRepo.AddAsync(payment);

        try
        {
            GatewayResult result = await _policy.ExecuteAsync(() => _gateway.ChargeAsync(payment.Id, payment.Amount));

            payment.Status = result.Success ? PaymentStatus.Completed : PaymentStatus.Failed;
            payment.GatewayTransactionId = result.Success ? result.TransactionId : null;
            payment.UpdatedAt = DateTime.UtcNow;
            await _paymentRepo.UpdateAsync(payment);

            _logger.LogInformation("Payment {Id} for order {OrderId}: {Status}", payment.Id, payment.OrderId, payment.Status);
        }
        catch (BrokenCircuitException)
        {
            payment.Status = PaymentStatus.Failed;
            payment.UpdatedAt = DateTime.UtcNow;
            await _paymentRepo.UpdateAsync(payment);
            _logger.LogError("Payment {Id} failed: circuit breaker open", payment.Id);
        }

        return MapToResponse(payment);
    }

    public async Task<PaymentResponse?> GetByOrderIdAsync(long orderId)
    {
        var payment = await _paymentRepo.GetByOrderIdAsync(orderId);
        return payment is null ? null : MapToResponse(payment);
    }

    public async Task<RefundResponse> ProcessRefundAsync(long orderId, string idempotencyKey)
    {
        var existingRefund = await _refundRepo.GetByIdempotencyKeyAsync(idempotencyKey);
        if (existingRefund is not null)
        {
            _logger.LogInformation("Idempotent refund hit for key {Key}", idempotencyKey);
            return MapRefundToResponse(existingRefund);
        }

        var payment = await _paymentRepo.GetByOrderIdAsync(orderId)
            ?? throw new KeyNotFoundException($"No payment found for order {orderId}");

        var refund = new Refund
        {
            Id = Guid.NewGuid(),
            PaymentId = payment.Id,
            OrderId = orderId,
            IdempotencyKey = idempotencyKey,
            Status = RefundStatus.Completed,
            CreatedAt = DateTime.UtcNow
        };

        payment.Status = PaymentStatus.Refunded;
        payment.UpdatedAt = DateTime.UtcNow;

        await _refundRepo.AddAsync(refund);
        await _paymentRepo.UpdateAsync(payment);

        _logger.LogInformation("Refund {Id} completed for order {OrderId}", refund.Id, orderId);
        return MapRefundToResponse(refund);
    }

    private static PaymentResponse MapToResponse(Payment p) =>
        new(p.Id, p.OrderId, p.Status.ToString(), p.Amount, p.CreatedAt);

    private static RefundResponse MapRefundToResponse(Refund r) =>
        new(r.Id, r.OrderId, r.Status.ToString(), r.CreatedAt);
}
