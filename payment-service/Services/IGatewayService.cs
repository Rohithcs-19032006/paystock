namespace PaymentService.Services;

public interface IGatewayService
{
    Task<GatewayResult> ChargeAsync(Guid paymentId, decimal amount);
}

public record GatewayResult(bool Success, string TransactionId, string? ErrorMessage);
