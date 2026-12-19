package floopy.dev.cybercore.dao;

public record Balance(long total, long reserved) {
    public long available() { return total - reserved; }
}
