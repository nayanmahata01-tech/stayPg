package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"stay_id"}))
public class DepositSettlement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    @ManyToOne(optional=false) Booking stay;
    public Booking getStay() { return stay; }
    long collected;
    public long getCollected() { return collected; }
    long deducted;
    public long getDeducted() { return deducted; }
    long refund;
    public long getRefund() { return refund; }
    @Column(length=4000) String deductions;
    public String getDeductions() { return deductions; }
    LocalDateTime refundedAt;
    public LocalDateTime getRefundedAt() { return refundedAt; }
}
interface DepositSettlementRepository extends JpaRepository<DepositSettlement,Long> {
    Optional<DepositSettlement> findByStay(Booking stay);
    List<DepositSettlement> findByStayBedRoomPgAndRefundedAtGreaterThanEqualAndRefundedAtLessThan(Pg pg,LocalDateTime start,LocalDateTime end);
}
