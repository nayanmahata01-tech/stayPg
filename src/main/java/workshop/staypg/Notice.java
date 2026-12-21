package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
public class Notice {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @ManyToOne(optional=false) Pg pg;
    @Column(length=2000) String message;
    boolean active;
    public Long getId() { return id; }
    public Pg getPg() { return pg; }
    public String getMessage() { return message; }
    public boolean getActive() { return active; }
}
interface NoticeRepository extends JpaRepository<Notice, Long> {
    List<Notice> findByPgOwnerOrderByIdDesc(String owner);
    @org.springframework.data.jpa.repository.Query("select n from Notice n where n.active=true and exists (select b from Booking b where b.bed.room.pg=n.pg and b.applicant=:resident and b.checkedInAt is not null and b.checkedOutAt is null) order by n.id desc")
    List<Notice> visible(String resident);
}
