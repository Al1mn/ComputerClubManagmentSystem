package floopy.dev.cybercore.service;

import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.model.Computer;
import floopy.dev.cybercore.repository.BookingRepository;
import floopy.dev.cybercore.repository.ComputerRepository;
import floopy.dev.cybercore.repository.ZoneRepository;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static floopy.dev.cybercore.exception.ClubException.require;

@Service
@Transactional
public class FloorService {
    private final ComputerRepository computers;
    private final ZoneRepository zones;
    private final BookingRepository bookings;

    public FloorService(ComputerRepository computers, ZoneRepository zones, BookingRepository bookings) {
        this.computers = computers;
        this.zones = zones;
        this.bookings = bookings;
    }

    public void save(Long id, String code, long zoneId, String hardware, boolean maintenance) {
        require(code.matches("[a-zA-Z0-9-]{1,16}") && !hardware.isBlank() && hardware.length() <= 160,
                "Проверьте номер ПК и описание оборудования.");
        var pc = id == null ? new Computer() : computers.lockById(id).orElseThrow(ClubException::missing);
        require(id == null || !bookings.inUse(id), "Сначала завершите игры и отмените брони этого ПК.");
        var zone = zones.findById(zoneId).orElseThrow(ClubException::missing);
        pc.configure(code.toUpperCase(Locale.ROOT), zone, hardware.strip(), maintenance);
        computers.saveAndFlush(pc);
    }

    public void setRate(long zoneId, int rate) {
        require(rate >= 1 && rate <= 100_000, "Тариф от 1 до 100 000 ₸/час.");
        zones.findById(zoneId).orElseThrow(ClubException::missing).setHourlyRate(rate);
    }
}
