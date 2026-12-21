package workshop.staypg;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"recipient","event_key"}))
public class InboxItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    public Long getId() { return id; }
    String recipient;
    public String getRecipient() { return recipient; }
    String eventKey;
    public String getEventKey() { return eventKey; }
    String message;
    public String getMessage() { return message; }
    String link;
    public String getLink() { return link; }
    boolean seen;
    public boolean getSeen() { return seen; }
    LocalDateTime createdAt;
    public LocalDateTime getCreatedAt() { return createdAt; }
}
interface InboxItemRepository extends JpaRepository<InboxItem,Long> {
    List<InboxItem> findByRecipientOrderByIdDesc(String recipient);
    long countByRecipientAndSeenFalse(String recipient);
}
