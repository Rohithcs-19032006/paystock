using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using PaymentService.DTOs;
using PaymentService.Services;

namespace PaymentService.Controllers;

[ApiController]
[Route("api/payments")]
[Authorize]
public class PaymentsController : ControllerBase
{
    private readonly IPaymentService _paymentService;
    private readonly ILogger<PaymentsController> _logger;

    public PaymentsController(IPaymentService paymentService, ILogger<PaymentsController> logger)
    {
        _paymentService = paymentService;
        _logger = logger;
    }

    [HttpPost]
    public async Task<ActionResult<PaymentResponse>> CreatePayment([FromBody] CreatePaymentRequest request)
    {
        if (!ModelState.IsValid)
            return ValidationProblem(ModelState);

        string idempotencyKey = Request.Headers["Idempotency-Key"].FirstOrDefault()
            ?? throw new InvalidOperationException("Idempotency-Key header is required");

        var response = await _paymentService.ProcessPaymentAsync(request, idempotencyKey);
        return Ok(response);
    }

    [HttpGet("{orderId:long}")]
    public async Task<ActionResult<PaymentResponse>> GetPayment([FromRoute] long orderId)
    {
        var response = await _paymentService.GetByOrderIdAsync(orderId);
        if (response is null)
            return NotFound(new { message = $"No payment found for order {orderId}" });
        return Ok(response);
    }

    [HttpPost("{orderId:long}/refund")]
    public async Task<ActionResult<RefundResponse>> Refund([FromRoute] long orderId)
    {
        string idempotencyKey = Request.Headers["Idempotency-Key"].FirstOrDefault()
            ?? $"refund-{orderId}";

        var response = await _paymentService.ProcessRefundAsync(orderId, idempotencyKey);
        return Ok(response);
    }
}
