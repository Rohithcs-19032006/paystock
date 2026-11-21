namespace PaymentService.Config;

public class GatewayOptions
{
    public double FailureRate { get; set; } = 0.2;
    public int MinLatencyMs { get; set; } = 100;
    public int MaxLatencyMs { get; set; } = 500;
}
