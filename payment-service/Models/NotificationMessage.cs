namespace PaymentService.Models;

public class NotificationMessage
{
    public long OrderId { get; set; }
    public string CustomerId { get; set; } = default!;
    public string EventType { get; set; } = default!;
    public string Status { get; set; } = default!;
    public decimal Amount { get; set; }
    public DateTime OccurredAt { get; set; }
    public string CorrelationId { get; set; } = default!;
    public int RetryCount { get; set; } = 0;
}
