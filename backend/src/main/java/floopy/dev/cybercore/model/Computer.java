package floopy.dev.cybercore.model;

import jakarta.persistence.*;

@Entity
public class Computer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    @ManyToOne(optional = false)
    private Zone zone;
    private String hardware;
    private boolean maintenance;

    public void configure(String code, Zone zone, String hardware, boolean maintenance) {
        this.code = code;
        this.zone = zone;
        this.hardware = hardware;
        this.maintenance = maintenance;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public Zone getZone() { return zone; }
    public String getHardware() { return hardware; }
    public boolean isMaintenance() { return maintenance; }
}
