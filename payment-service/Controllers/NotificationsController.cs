using System.Threading.Channels;
using Microsoft.AspNetCore.Mvc;
using PaymentService.Models;

namespace PaymentService.Controllers;

[ApiController]
[Route("api/notifications")]
public class NotificationsController : ControllerBase
{
    private readonly Channel<NotificationMessage> _channel;
    private readonly ILogger<NotificationsController> _logger;

    public NotificationsController(Channel<NotificationMessage> channel, ILogger<NotificationsController> logger)
    {
        _channel = channel;
        _logger = logger;
    }

    [HttpPost]
    public async Task<IActionResult> Receive([FromBody] NotificationMessage message)
    {
        message.CorrelationId = Request.Headers["X-Correlation-Id"].FirstOrDefault() ?? string.Empty;
        await _channel.Writer.WriteAsync(message);
        _logger.LogDebug("Notification enqueued for order {OrderId}, event {EventType}",
            message.OrderId, message.EventType);
        return Accepted();
    }
}
