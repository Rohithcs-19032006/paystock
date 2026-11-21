namespace PaymentService.Models;

public class Refund
{
    public Guid Id { get; set; }
    public Guid PaymentId { get; set; }
    public long OrderId { get; set; }
    public string IdempotencyKey { get; set; } = default!;
    public RefundStatus Status { get; set; }
    public DateTime CreatedAt { get; set; }

    public Payment Payment { get; set; } = default!;
}
