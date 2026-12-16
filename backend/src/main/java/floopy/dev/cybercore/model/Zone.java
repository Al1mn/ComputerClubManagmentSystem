package floopy.dev.cybercore.model;

import jakarta.persistence.*;

@Entity
public class Zone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private int hourlyRate;

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(int rate) { hourlyRate = rate; }
}
