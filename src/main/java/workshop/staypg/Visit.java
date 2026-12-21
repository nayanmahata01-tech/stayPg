package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
public class Visit {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @ManyToOne(optional=false) Pg pg;
    String resident;
    LocalDateTime slot;
    String status;
    public Long getId() { return id; }
    public Pg getPg() { return pg; }
    public String getResident() { return resident; }
    public LocalDateTime getSlot() { return slot; }
    public String getStatus() { return status; }
}
interface VisitRepository extends JpaRepository<Visit, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select v from Visit v where v.id=:id")
    Optional<Visit> lockVisit(long id);
    List<Visit> findByResidentOrderBySlotDesc(String resident);
    List<Visit> findByPgOwnerOrderBySlotDesc(String owner);
    boolean existsByPgAndResidentAndSlotAndStatusIn(Pg pg,String resident,LocalDateTime slot,List<String> statuses);
}
