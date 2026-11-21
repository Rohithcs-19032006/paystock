namespace PaymentService.DTOs;

public record PaymentResponse(
    Guid PaymentId,
    long OrderId,
    string Status,
    decimal Amount,
    DateTime CreatedAt
);
