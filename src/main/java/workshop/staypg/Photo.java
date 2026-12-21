package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
public class Photo {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @ManyToOne(optional=false) Pg pg;
    String filename;
    String caption;
    int position;
    public Long getId() { return id; }
    public Pg getPg() { return pg; }
    public String getFilename() { return filename; }
    public String getCaption() { return caption; }
    public int getPosition() { return position; }
}
interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findByPgOrderByPositionAscIdAsc(Pg pg);
}
