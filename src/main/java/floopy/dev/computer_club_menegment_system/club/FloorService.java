package floopy.dev.computer_club_menegment_system.club;

import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static floopy.dev.computer_club_menegment_system.club.ClubException.require;

@Service
@Transactional
class FloorService {
    private final Computers computers;
    private final Zones zones;
    private final Bookings bookings;

    FloorService(Computers computers, Zones zones, Bookings bookings) {
        this.computers = computers;
        this.zones = zones;
        this.bookings = bookings;
    }

    void save(Long id, String code, long zoneId, String hardware, boolean maintenance) {
        require(code.matches("[a-zA-Z0-9-]{1,16}") && !hardware.isBlank() && hardware.length() <= 160,
                "Проверьте номер ПК и описание оборудования.");
        var pc = id == null ? new Computer() : computers.lockById(id).orElseThrow(ClubException::missing);
        require(id == null || !bookings.inUse(id), "Сначала завершите игры и отмените брони этого ПК.");
        pc.zone = zones.findById(zoneId).orElseThrow(ClubException::missing);
        pc.code = code.toUpperCase(Locale.ROOT);
        pc.hardware = hardware.strip();
        pc.maintenance = maintenance;
        computers.saveAndFlush(pc);
    }

    void setRate(long zoneId, int rate) {
        require(rate >= 1 && rate <= 100_000, "Тариф от 1 до 100 000 ₸/час.");
        zones.findById(zoneId).orElseThrow(ClubException::missing).hourlyRate = rate;
    }
}
