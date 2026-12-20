package workshop.staypg;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "label"}))
public class Bed {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Column(nullable = false) String label;
    @ManyToOne(optional = false) Room room;
    @Enumerated(EnumType.STRING) @Column(nullable = false) Status status;
    protected Bed() {}

    Bed(String label, Room room, Status status) {
        this.label = label;
        this.room = room;
        this.status = status;
    }

    public Room getRoom() { return room; }
    public Long getId() { return id; }
    public String getLabel() { return label; }
    public Status getStatus() { return status; }
}
