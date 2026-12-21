package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
public class Ticket {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @ManyToOne(optional=false) Booking stay;
    String category;
    String title;
    @Column(length=2000) String description;
    String status;
    @Column(length=2000) String resolution;
    public Long getId() { return id; }
    public Booking getStay() { return stay; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getResolution() { return resolution; }
}
interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByStayApplicantOrderByIdDesc(String resident);
    List<Ticket> findByStayBedRoomPgOwnerOrderByIdDesc(String owner);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select t from Ticket t where t.id=:id and t.stay.bed.room.pg.owner=:owner")
    Optional<Ticket> lockOwned(long id,String owner);
}
