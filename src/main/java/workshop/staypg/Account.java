package workshop.staypg;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Column(nullable=false, unique=true) String username;
    @Column(nullable=false) String passwordHash;
    @Enumerated(EnumType.STRING) Role role;
    enum Role { OWNER, RESIDENT }
    protected Account() {}
    Account(String username, String hash, Role role) {
        this.username = username;
        this.passwordHash = hash;
        this.role = role;
    }
}
interface AccountRepository extends JpaRepository<Account, Long> {
    java.util.Optional<Account> findByUsername(String username);
}
