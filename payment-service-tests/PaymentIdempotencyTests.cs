using NSubstitute;
using PaymentService.DTOs;
using PaymentService.Models;
using PaymentService.Repositories;
using PaymentService.Services;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using PaymentService.Config;

namespace PaymentService.Tests;

public class PaymentIdempotencyTests
{
    private readonly IPaymentRepository _paymentRepo;
    private readonly IRefundRepository _refundRepo;
    private readonly IGatewayService _gateway;
    private readonly IPaymentService _sut;

    public PaymentIdempotencyTests()
    {
        _paymentRepo = Substitute.For<IPaymentRepository>();
        _refundRepo = Substitute.For<IRefundRepository>();
        _gateway = Substitute.For<IGatewayService>();
        _sut = new Services.PaymentService(_paymentRepo, _refundRepo, _gateway,
            NullLogger<Services.PaymentService>.Instance);
    }

    [Fact]
    public async Task SameIdempotencyKey_ChargesOnlyOnce()
    {
        var existingPayment = new Payment
        {
            Id = Guid.NewGuid(),
            OrderId = 42L,
            CustomerId = "customer-1",
            Amount = 100m,
            IdempotencyKey = "key-abc",
            Status = PaymentStatus.Completed,
            CreatedAt = DateTime.UtcNow,
            UpdatedAt = DateTime.UtcNow
        };

        // First call: key not found — charges gateway
        _paymentRepo.GetByIdempotencyKeyAsync("key-abc").Returns((Payment?)null, existingPayment);
        _paymentRepo.AddAsync(Arg.Any<Payment>()).ReturnsForAnyArgs(async (c) => c.ArgAt<Payment>(0));
        _paymentRepo.UpdateAsync(Arg.Any<Payment>()).Returns(Task.CompletedTask);
        _gateway.ChargeAsync(Arg.Any<Guid>(), Arg.Any<decimal>())
            .Returns(new GatewayResult(true, "txn-1", null));

        var request = new CreatePaymentRequest { OrderId = 42L, CustomerId = "customer-1", Amount = 100m };
        var first = await _sut.ProcessPaymentAsync(request, "key-abc");

        // Second call: key found — returns stored result, no gateway call
        var second = await _sut.ProcessPaymentAsync(request, "key-abc");

        // Gateway should have been called exactly once
        await _gateway.Received(1).ChargeAsync(Arg.Any<Guid>(), Arg.Any<decimal>());
        Assert.Equal(first.Status, second.Status);
    }

    [Fact]
    public async Task DifferentIdempotencyKeys_ChargesTwice()
    {
        _paymentRepo.GetByIdempotencyKeyAsync(Arg.Any<string>()).Returns((Payment?)null);
        _paymentRepo.AddAsync(Arg.Any<Payment>()).ReturnsForAnyArgs(async (c) => c.ArgAt<Payment>(0));
        _paymentRepo.UpdateAsync(Arg.Any<Payment>()).Returns(Task.CompletedTask);
        _gateway.ChargeAsync(Arg.Any<Guid>(), Arg.Any<decimal>())
            .Returns(new GatewayResult(true, "txn-x", null));

        var request = new CreatePaymentRequest { OrderId = 1L, CustomerId = "c", Amount = 50m };

        await _sut.ProcessPaymentAsync(request, "key-1");
        await _sut.ProcessPaymentAsync(request, "key-2");

        await _gateway.Received(2).ChargeAsync(Arg.Any<Guid>(), Arg.Any<decimal>());
    }
}
