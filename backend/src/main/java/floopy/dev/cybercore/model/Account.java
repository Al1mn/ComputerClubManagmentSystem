package floopy.dev.cybercore.model;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(name = "club_user")
public class Account {
    public enum Role { CUSTOMER, ADMIN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String name;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;

    protected Account() {}

    public Account(String email, String name, String passwordHash, Role role) {
        this.email = normalize(email);
        this.name = name.strip();
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public boolean isAdmin() { return role == Role.ADMIN; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
}
