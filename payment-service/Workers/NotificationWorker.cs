using System.Text.Json;
using System.Threading.Channels;
using PaymentService.Models;
using PaymentService.Repositories;

namespace PaymentService.Workers;

public class NotificationWorker : BackgroundService
{
    private readonly Channel<NotificationMessage> _channel;
    private readonly IServiceScopeFactory _scopeFactory;
    private readonly ILogger<NotificationWorker> _logger;
    private const int MaxRetries = 3;

    public NotificationWorker(
        Channel<NotificationMessage> channel,
        IServiceScopeFactory scopeFactory,
        ILogger<NotificationWorker> logger)
    {
        _channel = channel;
        _scopeFactory = scopeFactory;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        await foreach (var message in _channel.Reader.ReadAllAsync(stoppingToken))
        {
            await ProcessWithRetryAsync(message, stoppingToken);
        }
    }

    private async Task ProcessWithRetryAsync(NotificationMessage message, CancellationToken ct)
    {
        for (int attempt = 1; attempt <= MaxRetries; attempt++)
        {
            try
            {
                await DeliverAsync(message, ct);
                _logger.LogDebug("Notification delivered for order {OrderId} on attempt {Attempt}",
                    message.OrderId, attempt);
                return;
            }
            catch (Exception ex)
            {
                _logger.LogWarning(ex, "Notification attempt {Attempt}/{Max} failed for order {OrderId}",
                    attempt, MaxRetries, message.OrderId);

                if (attempt < MaxRetries)
                    await Task.Delay(TimeSpan.FromSeconds(Math.Pow(2, attempt)), ct);
            }
        }

        await MoveToDeadLetterAsync(message);
    }

    // Protected virtual so test subclasses can override delivery behavior.
    protected virtual Task DeliverAsync(NotificationMessage message, CancellationToken ct)
    {
        return Task.CompletedTask;
    }

    private async Task MoveToDeadLetterAsync(NotificationMessage message)
    {
        try
        {
            using var scope = _scopeFactory.CreateScope();
            var repo = scope.ServiceProvider.GetRequiredService<IDeadLetterRepository>();
            var entry = new DeadLetterEntry
            {
                Id = Guid.NewGuid(),
                OrderId = message.OrderId,
                Payload = JsonSerializer.Serialize(message),
                Reason = $"Notification delivery failed after {MaxRetries} retries",
                CreatedAt = DateTime.UtcNow
            };
            await repo.AddAsync(entry);
            _logger.LogError("Notification for order {OrderId} moved to dead letter after {Max} retries",
                message.OrderId, MaxRetries);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to write dead letter entry for order {OrderId}", message.OrderId);
        }
    }
}
