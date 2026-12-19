package floopy.dev.cybercore.dao;

import java.util.List;

public record DashboardResponse(List<Game> games, List<Game> history, List<Payment> payments,
                                List<Rate> zones, Balance balance, boolean pending, boolean more, long unread) {

    public record Rate(long id, String name, int hourlyRate) {}

    public record Game(long id, String pc, String customer, String time, String state,
                       boolean active, boolean canStart, int amount, long deadline) {}

    public record Payment(long id, String customer, String time, String state, int amount) {}
}
