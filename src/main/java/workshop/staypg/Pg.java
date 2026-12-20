package workshop.staypg;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"owner", "label"}))
public class Pg {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Column(nullable = false) String label;
    String owner;
    String city;
    String locality;
    Integer rent;
    Integer deposit;
    public String getLocality() { return locality; }
    public Integer getRent() { return rent; }
    public Integer getDeposit() { return deposit; }
    public long getTotal() { return (long) rent + deposit; }

    protected Pg() {}

    Pg(String label, String owner, String city) {
        this.label = label;
        this.owner = owner;
        this.city = city;
    }

    public Long getId() { return id; }
    public String getLabel() { return label; }
    public String getCity() { return city; }
}
