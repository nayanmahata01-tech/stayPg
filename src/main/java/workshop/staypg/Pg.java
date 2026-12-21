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

    Boolean paused;
    public boolean getPaused() { return Boolean.TRUE.equals(paused); }
    String address;
    String landmark;
    @Column(length=2000) String description;
    @Column(length=2000) String houseRules;
    Boolean wifi, meals, laundry, parking;
    public String getAddress() { return address; }
    public String getLandmark() { return landmark; }
    public String getDescription() { return description; }
    public String getHouseRules() { return houseRules; }
    public boolean getWifi() { return Boolean.TRUE.equals(wifi); }
    public boolean getMeals() { return Boolean.TRUE.equals(meals); }
    public boolean getLaundry() { return Boolean.TRUE.equals(laundry); }
    public boolean getParking() { return Boolean.TRUE.equals(parking); }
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
