package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
public class ChecklistRevision {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    @ManyToOne(optional=false) Booking stay;
    public Booking getStay() { return stay; }
    boolean keysReceived;
    public boolean getKeysReceived() { return keysReceived; }
    String furniture;
    public String getFurniture() { return furniture; }
    Long meter;
    public Long getMeter() { return meter; }
    String notes;
    public String getNotes() { return notes; }
    LocalDateTime recordedAt;
    public LocalDateTime getRecordedAt() { return recordedAt; }
    LocalDateTime ownerAck;
    public LocalDateTime getOwnerAck() { return ownerAck; }
    LocalDateTime residentAck;
    public LocalDateTime getResidentAck() { return residentAck; }
}
interface ChecklistRevisionRepository extends JpaRepository<ChecklistRevision,Long> {
    List<ChecklistRevision> findByStayOrderByIdDesc(Booking stay);
}
