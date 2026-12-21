package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"stay_id","request_key"}))
public class StayTransfer {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    @ManyToOne(optional=false) Booking stay;
    public Booking getStay() { return stay; }
    @ManyToOne(optional=false) Bed sourceBed;
    public Bed getSourceBed() { return sourceBed; }
    @ManyToOne(optional=false) Bed targetBed;
    public Bed getTargetBed() { return targetBed; }
    String requestKey;
    public String getRequestKey() { return requestKey; }
    LocalDateTime movedAt;
    public LocalDateTime getMovedAt() { return movedAt; }
}
interface StayTransferRepository extends JpaRepository<StayTransfer,Long> {
    List<StayTransfer> findByStayOrderByIdDesc(Booking stay);
    Optional<StayTransfer> findByStayAndRequestKey(Booking stay,String requestKey);
}
