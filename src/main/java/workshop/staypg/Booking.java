package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Booking {
    public enum State { Pending, Approved, Declined, Cancelled, Closed }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @ManyToOne(optional = false) Bed bed;
    String applicant;
    LocalDate moveIn;
    int rent;
    int deposit;
    @Enumerated(EnumType.STRING) State state;
    String reason;
    java.time.LocalDateTime checkedInAt;
    public java.time.LocalDateTime getCheckedInAt() { return checkedInAt; }
    public String getStatusLabel() { return checkedInAt == null ? state.name() : "Checked in"; }

    protected Booking() {}
    Booking(Bed bed, String applicant, LocalDate moveIn) {
        this.bed = bed;
        this.applicant = applicant;
        this.moveIn = moveIn;
        rent = bed.room.pg.rent;
        deposit = bed.room.pg.deposit;
        state = State.Pending;
    }
    void close(String reason) {
        state = State.Closed;
        this.reason = reason;
    }
    public Long getId() { return id; }
    public Bed getBed() { return bed; }
    public String getApplicant() { return applicant; }
    public LocalDate getMoveIn() { return moveIn; }
    public int getRent() { return rent; }
    public int getDeposit() { return deposit; }
    public State getState() { return state; }
    public String getReason() { return reason; }
}
