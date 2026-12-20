package workshop.staypg;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"pg_id", "label"}))
public class Room {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Column(nullable = false) String label;
    @ManyToOne(optional = false) Pg pg;
    protected Room() {}

    Room(String label, Pg pg) {
        this.label = label;
        this.pg = pg;
    }

    public Pg getPg() { return pg; }
    public Long getId() { return id; }
    public String getLabel() { return label; }
}
