using Microsoft.EntityFrameworkCore;
using PaymentService.Data;
using PaymentService.Models;

namespace PaymentService.Repositories;

public class RefundRepository : IRefundRepository
{
    private readonly PaymentDbContext _db;

    public RefundRepository(PaymentDbContext db)
    {
        _db = db;
    }

    public Task<Refund?> GetByIdempotencyKeyAsync(string key) =>
        _db.Refunds.FirstOrDefaultAsync(r => r.IdempotencyKey == key);

    public async Task<Refund> AddAsync(Refund refund)
    {
        _db.Refunds.Add(refund);
        await _db.SaveChangesAsync();
        return refund;
    }
}
