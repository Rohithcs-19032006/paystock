using Microsoft.EntityFrameworkCore;

namespace PaymentService.Models;

[Index(nameof(IdempotencyKey), IsUnique = true)]
public class Payment
{
    public Guid Id { get; set; }
    public long OrderId { get; set; }
    public string CustomerId { get; set; } = default!;
    public decimal Amount { get; set; }
    public string IdempotencyKey { get; set; } = default!;
    public PaymentStatus Status { get; set; }
    public string? GatewayTransactionId { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }
}
