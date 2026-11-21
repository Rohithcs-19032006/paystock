using Microsoft.EntityFrameworkCore;
using PaymentService.Models;

namespace PaymentService.Data;

public class PaymentDbContext : DbContext
{
    public PaymentDbContext(DbContextOptions<PaymentDbContext> options) : base(options) { }

    public DbSet<Payment> Payments => Set<Payment>();
    public DbSet<Refund> Refunds => Set<Refund>();
    public DbSet<DeadLetterEntry> DeadLetterEntries => Set<DeadLetterEntry>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<Payment>(entity =>
        {
            entity.HasIndex(p => p.IdempotencyKey)
                  .IsUnique()
                  .HasDatabaseName("IX_Payments_IdempotencyKey");
        });

        modelBuilder.Entity<Refund>(entity =>
        {
            entity.HasIndex(r => r.IdempotencyKey)
                  .IsUnique()
                  .HasDatabaseName("IX_Refunds_IdempotencyKey");

            entity.HasOne(r => r.Payment)
                  .WithMany()
                  .HasForeignKey(r => r.PaymentId);
        });

        modelBuilder.Entity<DeadLetterEntry>(entity =>
        {
            entity.Property(d => d.Payload)
                  .HasColumnType("jsonb");
        });
    }
}
