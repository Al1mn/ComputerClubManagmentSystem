package floopy.dev.cybercore.exception;

public class ClubException extends RuntimeException {
    public ClubException(String message) {
        super(message);
    }

    public static void require(boolean condition, String message) {
        if (!condition) throw new ClubException(message);
    }

    public static ClubException missing() {
        return new ClubException("Запись не найдена. Обновите страницу.");
    }
}
