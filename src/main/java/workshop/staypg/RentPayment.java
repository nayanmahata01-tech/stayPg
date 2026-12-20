package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"booking_id", "rent_month"}))
class RentPayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "booking_id") Booking booking;
    @Column(name = "rent_month", nullable = false) LocalDate month;
    @Column(nullable = false) int amount;
    @Column(nullable = false) LocalDateTime receivedAt;

    protected RentPayment() {}

    RentPayment(Booking booking, LocalDate month) {
        this.booking = booking;
        this.month = month;
        this.amount = booking.rent;
        this.receivedAt = LocalDateTime.now();
    }
}
