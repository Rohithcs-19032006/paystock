using PaymentService.Models;

namespace PaymentService.Repositories;

public interface IPaymentRepository
{
    Task<Payment?> GetByIdempotencyKeyAsync(string key);
    Task<Payment?> GetByOrderIdAsync(long orderId);
    Task<Payment> AddAsync(Payment payment);
    Task UpdateAsync(Payment payment);
}
