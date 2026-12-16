package floopy.dev.computer_club_menegment_system.club;

import jakarta.persistence.*;

@Entity
class Computer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String code;
    @ManyToOne(optional = false)
    Zone zone;
    String hardware;
    boolean maintenance;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public Zone getZone() { return zone; }
    public String getHardware() { return hardware; }
    public boolean isMaintenance() { return maintenance; }
}
