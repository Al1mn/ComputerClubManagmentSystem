package floopy.dev.computer_club_menegment_system.club;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
class TopUp {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    Account customer;
    int amount;
    Instant requestedAt;
    Instant reviewedAt;
    @ManyToOne
    @JoinColumn(name = "reviewed_by")
    Account reviewer;
    Boolean approved;

    protected TopUp() {}

    TopUp(Account customer, int amount, Instant now) {
        this.customer = customer;
        this.amount = amount;
        requestedAt = now;
    }
}
