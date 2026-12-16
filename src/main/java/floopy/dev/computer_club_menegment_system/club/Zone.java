package floopy.dev.computer_club_menegment_system.club;

import jakarta.persistence.*;

@Entity
class Zone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String name;
    int hourlyRate;

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getHourlyRate() { return hourlyRate; }
}
