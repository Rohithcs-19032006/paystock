using PaymentService.DTOs;

namespace PaymentService.Services;

public interface IPaymentService
{
    Task<PaymentResponse> ProcessPaymentAsync(CreatePaymentRequest request, string idempotencyKey);
    Task<PaymentResponse?> GetByOrderIdAsync(long orderId);
    Task<RefundResponse> ProcessRefundAsync(long orderId, string idempotencyKey);
}
