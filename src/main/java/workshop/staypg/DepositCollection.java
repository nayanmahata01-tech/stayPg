package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"stay_id","request_key"}))
public class DepositCollection {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    @ManyToOne(optional=false) Booking stay;
    public Booking getStay() { return stay; }
    int amount;
    public int getAmount() { return amount; }
    String requestKey;
    public String getRequestKey() { return requestKey; }
    LocalDateTime receivedAt;
    public LocalDateTime getReceivedAt() { return receivedAt; }
}
interface DepositCollectionRepository extends JpaRepository<DepositCollection,Long> {
    List<DepositCollection> findByStayOrderById(Booking stay);
    boolean existsByStayAndRequestKey(Booking stay,String key);
    List<DepositCollection> findByStayBedRoomPgAndReceivedAtGreaterThanEqualAndReceivedAtLessThan(Pg pg,LocalDateTime start,LocalDateTime end);
}
