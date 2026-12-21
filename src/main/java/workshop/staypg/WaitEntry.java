package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"pg_id","resident"}))
public class WaitEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    @ManyToOne(optional=false) Pg pg;
    public Pg getPg() { return pg; }
    String resident;
    public String getResident() { return resident; }
}
interface WaitEntryRepository extends JpaRepository<WaitEntry,Long> {
    List<WaitEntry> findByPg(Pg pg);
    Optional<WaitEntry> findByPgAndResident(Pg pg,String resident);
}
