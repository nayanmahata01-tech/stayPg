package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"pg_id","resident"}))
public class SavedPg {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @ManyToOne(optional=false) Pg pg;
    String resident;
    public Long getId() { return id; }
    public Pg getPg() { return pg; }
    public String getResident() { return resident; }
}
interface SavedPgRepository extends JpaRepository<SavedPg, Long> {
    List<SavedPg> findByResidentOrderByIdDesc(String resident);
    Optional<SavedPg> findByPgAndResident(Pg pg,String resident);
}
