namespace PaymentService.DTOs;

public record RefundResponse(
    Guid RefundId,
    long OrderId,
    string Status,
    DateTime CreatedAt
);
