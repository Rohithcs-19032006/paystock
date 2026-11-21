namespace PaymentService.Models;

public class DeadLetterEntry
{
    public Guid Id { get; set; }
    public long OrderId { get; set; }
    public string Payload { get; set; } = default!;
    public string Reason { get; set; } = default!;
    public DateTime CreatedAt { get; set; }
}
