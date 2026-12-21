package workshop.staypg;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"stay_id"}))
public class Review {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @ManyToOne(optional=false) Booking stay;
    int stars;
    @Column(length=2000) String comment;
    public Long getId() { return id; }
    public Booking getStay() { return stay; }
    public int getStars() { return stars; }
    public String getComment() { return comment; }
}
interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByStay(Booking stay);
    List<Review> findByStayBedRoomPgOrderByIdDesc(Pg pg);
}
