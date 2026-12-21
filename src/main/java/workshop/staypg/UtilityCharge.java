package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"stay_id","request_key"}))
public class UtilityCharge {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    @ManyToOne(optional=false) Booking stay;
    public Booking getStay() { return stay; }
    String category;
    public String getCategory() { return category; }
    LocalDate periodStart;
    public LocalDate getPeriodStart() { return periodStart; }
    int amount;
    public int getAmount() { return amount; }
    String description;
    public String getDescription() { return description; }
    String requestKey;
    public String getRequestKey() { return requestKey; }
    LocalDateTime paidAt;
    public LocalDateTime getPaidAt() { return paidAt; }
}
interface UtilityChargeRepository extends JpaRepository<UtilityCharge,Long> {
    List<UtilityCharge> findByStayOrderByIdDesc(Booking stay);
    boolean existsByStayAndRequestKey(Booking stay,String key);
    List<UtilityCharge> findByStayBedRoomPgAndPaidAtGreaterThanEqualAndPaidAtLessThan(Pg pg,LocalDateTime start,LocalDateTime end);
}
