package floopy.dev.computer_club_menegment_system.club;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(name = "club_user")
class Account {
    enum Role { CUSTOMER, ADMIN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String email;
    String name;
    String passwordHash;
    @Enumerated(EnumType.STRING)
    Role role;

    protected Account() {}

    Account(String email, String name, String passwordHash, Role role) {
        this.email = normalize(email);
        this.name = name.strip();
        this.passwordHash = passwordHash;
        this.role = role;
    }

    static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public boolean isAdmin() { return role == Role.ADMIN; }
}
