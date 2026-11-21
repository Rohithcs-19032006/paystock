using System.ComponentModel.DataAnnotations;

namespace PaymentService.DTOs;

// IdempotencyKey is extracted from the X-Idempotency-Key request header, not from the body.
public class CreatePaymentRequest
{
    [Required]
    public long OrderId { get; set; }

    [Required]
    public string CustomerId { get; set; } = default!;

    [Required]
    [Range(0.01, double.MaxValue, ErrorMessage = "Amount must be greater than 0.")]
    public decimal Amount { get; set; }
}
