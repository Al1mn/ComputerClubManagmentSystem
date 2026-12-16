package floopy.dev.computer_club_menegment_system.club;

class ClubException extends RuntimeException {
    ClubException(String message) {
        super(message);
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new ClubException(message);
    }

    static ClubException missing() {
        return new ClubException("Запись не найдена. Обновите страницу.");
    }
}
