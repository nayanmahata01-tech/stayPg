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
    java.time.LocalDate plannedDeparture;
    public java.time.LocalDate getPlannedDeparture() { return plannedDeparture; }
    String reason;
    java.time.LocalDateTime checkedInAt;
    public java.time.LocalDateTime getCheckedInAt() { return checkedInAt; }
    java.time.LocalDateTime checkedOutAt;
    public java.time.LocalDateTime getCheckedOutAt() { return checkedOutAt; }
    public String getStatusLabel() {
        if (checkedOutAt != null) return "Checked out";
        return checkedInAt == null ? state.name() : "Checked in";
    }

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
