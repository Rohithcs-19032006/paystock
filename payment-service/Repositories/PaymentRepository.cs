using Microsoft.EntityFrameworkCore;
using PaymentService.Data;
using PaymentService.Models;

namespace PaymentService.Repositories;

public class PaymentRepository : IPaymentRepository
{
    private readonly PaymentDbContext _db;

    public PaymentRepository(PaymentDbContext db)
    {
        _db = db;
    }

    public Task<Payment?> GetByIdempotencyKeyAsync(string key) =>
        _db.Payments.FirstOrDefaultAsync(p => p.IdempotencyKey == key);

    public Task<Payment?> GetByOrderIdAsync(long orderId) =>
        _db.Payments.FirstOrDefaultAsync(p => p.OrderId == orderId);

    public async Task<Payment> AddAsync(Payment payment)
    {
        _db.Payments.Add(payment);
        await _db.SaveChangesAsync();
        return payment;
    }

    public async Task UpdateAsync(Payment payment)
    {
        _db.Payments.Update(payment);
        await _db.SaveChangesAsync();
    }
}
