using PaymentService.Data;
using PaymentService.Models;

namespace PaymentService.Repositories;

public class DeadLetterRepository : IDeadLetterRepository
{
    private readonly PaymentDbContext _db;

    public DeadLetterRepository(PaymentDbContext db)
    {
        _db = db;
    }

    public async Task AddAsync(DeadLetterEntry entry)
    {
        _db.DeadLetterEntries.Add(entry);
        await _db.SaveChangesAsync();
    }
}
