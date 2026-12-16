package floopy.dev.cybercore.dto;

public record SessionResponse(String csrfToken, User user) {
    public record User(String name, String email, boolean admin) {}
}
