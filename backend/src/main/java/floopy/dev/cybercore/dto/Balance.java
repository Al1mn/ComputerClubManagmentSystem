package floopy.dev.cybercore.dto;

public record Balance(long total, long reserved) {
    public long available() { return total - reserved; }
}
