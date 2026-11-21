using PaymentService.Models;

namespace PaymentService.Repositories;

public interface IRefundRepository
{
    Task<Refund?> GetByIdempotencyKeyAsync(string key);
    Task<Refund> AddAsync(Refund refund);
}
