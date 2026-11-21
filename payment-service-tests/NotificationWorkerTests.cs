using System.Threading.Channels;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Logging.Abstractions;
using NSubstitute;
using PaymentService.Models;
using PaymentService.Repositories;
using PaymentService.Workers;

namespace PaymentService.Tests;

public class NotificationWorkerTests
{
    [Fact]
    public async Task SuccessfulDelivery_DoesNotWriteDeadLetter()
    {
        var deadLetterRepo = Substitute.For<IDeadLetterRepository>();
        var channel = Channel.CreateUnbounded<NotificationMessage>();
        var scopeFactory = BuildScopeFactory(deadLetterRepo);

        // Default worker with no-op delivery — should succeed immediately
        var worker = new NotificationWorker(channel, scopeFactory,
            NullLogger<NotificationWorker>.Instance);

        channel.Writer.TryWrite(new NotificationMessage
        {
            OrderId = 1L, CustomerId = "c", EventType = "ORDER_STATUS_CHANGED",
            Status = "CONFIRMED", Amount = 50m, OccurredAt = DateTime.UtcNow
        });
        channel.Writer.Complete();

        using var cts = new CancellationTokenSource(TimeSpan.FromSeconds(5));
        await worker.StartAsync(cts.Token);
        await Task.Delay(300);
        await worker.StopAsync(CancellationToken.None);

        await deadLetterRepo.DidNotReceive().AddAsync(Arg.Any<DeadLetterEntry>());
    }

    [Fact]
    public async Task DeadLetterPath_WritesEntryAfterExhaustedRetries()
    {
        var deadLetterRepo = Substitute.For<IDeadLetterRepository>();
        deadLetterRepo.AddAsync(Arg.Any<DeadLetterEntry>()).Returns(Task.CompletedTask);
        var scopeFactory = BuildScopeFactory(deadLetterRepo);

        var channel = Channel.CreateUnbounded<NotificationMessage>();

        // Worker whose delivery always throws — forces dead-letter after retries
        var worker = new AlwaysFailingNotificationWorker(channel, scopeFactory,
            NullLogger<NotificationWorker>.Instance);

        channel.Writer.TryWrite(new NotificationMessage
        {
            OrderId = 2L, CustomerId = "c", EventType = "ORDER_STATUS_CHANGED",
            Status = "CONFIRMED", Amount = 10m, OccurredAt = DateTime.UtcNow
        });
        channel.Writer.Complete();

        // Start, let retries run (exponential 2+4+8 = 14 s max, but we use short delays in tests)
        using var cts = new CancellationTokenSource(TimeSpan.FromSeconds(30));
        await worker.StartAsync(cts.Token);

        // Poll until the dead letter repo is called or timeout
        var deadline = DateTime.UtcNow.AddSeconds(20);
        while (DateTime.UtcNow < deadline)
        {
            await Task.Delay(500);
            var calls = deadLetterRepo.ReceivedCalls()
                .Where(c => c.GetMethodInfo().Name == nameof(IDeadLetterRepository.AddAsync))
                .ToList();
            if (calls.Count >= 1) break;
        }

        await worker.StopAsync(CancellationToken.None);

        await deadLetterRepo.Received(1).AddAsync(Arg.Is<DeadLetterEntry>(e => e.OrderId == 2L));
    }

    private static IServiceScopeFactory BuildScopeFactory(IDeadLetterRepository deadLetterRepo)
    {
        var services = new ServiceCollection();
        services.AddSingleton(deadLetterRepo);
        return services.BuildServiceProvider().GetRequiredService<IServiceScopeFactory>();
    }
}

internal class AlwaysFailingNotificationWorker : NotificationWorker
{
    public AlwaysFailingNotificationWorker(
        Channel<NotificationMessage> channel,
        IServiceScopeFactory scopeFactory,
        ILogger<NotificationWorker> logger)
        : base(channel, scopeFactory, logger) { }

    protected override Task DeliverAsync(NotificationMessage message, CancellationToken ct)
        => throw new InvalidOperationException("Simulated delivery failure");
}
