using NSubstitute;
using PaymentService.Models;
using PaymentService.Repositories;
using PaymentService.Services;
using Microsoft.Extensions.Logging.Abstractions;

namespace PaymentService.Tests;

public class RefundIdempotencyTests
{
    private readonly IPaymentRepository _paymentRepo;
    private readonly IRefundRepository _refundRepo;
    private readonly IGatewayService _gateway;
    private readonly IPaymentService _sut;

    public RefundIdempotencyTests()
    {
        _paymentRepo = Substitute.For<IPaymentRepository>();
        _refundRepo = Substitute.For<IRefundRepository>();
        _gateway = Substitute.For<IGatewayService>();
        _sut = new Services.PaymentService(_paymentRepo, _refundRepo, _gateway,
            NullLogger<Services.PaymentService>.Instance);
    }

    [Fact]
    public async Task SameRefundKey_ReturnsStoredResult()
    {
        var existingRefund = new Refund
        {
            Id = Guid.NewGuid(),
            OrderId = 10L,
            IdempotencyKey = "refund-10",
            Status = RefundStatus.Completed,
            CreatedAt = DateTime.UtcNow
        };

        _refundRepo.GetByIdempotencyKeyAsync("refund-10").Returns(existingRefund);

        var result = await _sut.ProcessRefundAsync(10L, "refund-10");

        Assert.Equal(existingRefund.Id, result.RefundId);
        // No payment lookup should happen when idempotency key already exists
        await _paymentRepo.DidNotReceive().GetByOrderIdAsync(Arg.Any<long>());
    }

    [Fact]
    public async Task NewRefundKey_ProcessesRefund()
    {
        var existingPayment = new Payment
        {
            Id = Guid.NewGuid(),
            OrderId = 20L,
            Status = PaymentStatus.Completed,
            Amount = 50m,
            CreatedAt = DateTime.UtcNow,
            UpdatedAt = DateTime.UtcNow,
            CustomerId = "c",
            IdempotencyKey = "pay-20"
        };

        _refundRepo.GetByIdempotencyKeyAsync("refund-20").Returns((Refund?)null);
        _paymentRepo.GetByOrderIdAsync(20L).Returns(existingPayment);
        _refundRepo.AddAsync(Arg.Any<Refund>()).Returns(c => c.ArgAt<Refund>(0));
        _paymentRepo.UpdateAsync(Arg.Any<Payment>()).Returns(Task.CompletedTask);

        var result = await _sut.ProcessRefundAsync(20L, "refund-20");

        Assert.Equal("Completed", result.Status);
        await _paymentRepo.Received(1).UpdateAsync(Arg.Is<Payment>(p => p.Status == PaymentStatus.Refunded));
    }

    [Fact]
    public async Task Refund_ThrowsWhenPaymentNotFound()
    {
        _refundRepo.GetByIdempotencyKeyAsync(Arg.Any<string>()).Returns((Refund?)null);
        _paymentRepo.GetByOrderIdAsync(99L).Returns((Payment?)null);

        await Assert.ThrowsAsync<KeyNotFoundException>(() =>
            _sut.ProcessRefundAsync(99L, "refund-99"));
    }
}
