package floopy.dev.cybercore.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class TopUp {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Account customer;
    private int amount;
    private Instant requestedAt;
    private Instant reviewedAt;
    @ManyToOne
    @JoinColumn(name = "reviewed_by")
    private Account reviewer;
    private Boolean approved;

    protected TopUp() {}

    public TopUp(Account customer, int amount, Instant now) {
        this.customer = customer;
        this.amount = amount;
        requestedAt = now;
    }

    public void review(Account reviewer, Instant now, boolean approved) {
        this.reviewer = reviewer;
        this.reviewedAt = now;
        this.approved = approved;
    }

    public Long getId() { return id; }
    public Account getCustomer() { return customer; }
    public int getAmount() { return amount; }
    public Instant getRequestedAt() { return requestedAt; }
    public Boolean getApproved() { return approved; }
}
