using Microsoft.Extensions.Options;
using PaymentService.Config;

namespace PaymentService.Services;

public class MockGatewayService : IGatewayService
{
    private readonly GatewayOptions _options;
    private readonly ILogger<MockGatewayService> _logger;
    private static readonly Random _rng = new();

    public MockGatewayService(IOptions<GatewayOptions> options, ILogger<MockGatewayService> logger)
    {
        _options = options.Value;
        _logger = logger;
    }

    public async Task<GatewayResult> ChargeAsync(Guid paymentId, decimal amount)
    {
        int latency = _rng.Next(_options.MinLatencyMs, _options.MaxLatencyMs + 1);
        await Task.Delay(latency);

        if (_rng.NextDouble() < _options.FailureRate)
        {
            _logger.LogWarning("Mock gateway: simulated failure for payment {PaymentId}", paymentId);
            return new GatewayResult(false, string.Empty, "Gateway declined");
        }

        string txId = $"TXN-{paymentId:N}";
        _logger.LogDebug("Mock gateway: success for payment {PaymentId}, txId={TxId}", paymentId, txId);
        return new GatewayResult(true, txId, null);
    }
}
