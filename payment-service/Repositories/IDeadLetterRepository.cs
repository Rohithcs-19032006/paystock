using PaymentService.Models;

namespace PaymentService.Repositories;

public interface IDeadLetterRepository
{
    Task AddAsync(DeadLetterEntry entry);
}
