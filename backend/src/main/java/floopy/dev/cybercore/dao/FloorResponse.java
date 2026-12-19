package floopy.dev.cybercore.dao;

import java.util.List;

public record FloorResponse(long now, List<Station> stations) {
    public record Interval(long start, long end, boolean active) {}

    public record Station(long id, String code, String zone, long zoneId, int rate,
                          String hardware, boolean maintenance, List<Interval> slots) {}
}
