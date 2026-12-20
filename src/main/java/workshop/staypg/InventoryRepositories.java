package workshop.staypg;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PgRepository extends JpaRepository<Pg, Long> {
    List<Pg> findByOwnerOrderByLabel(String owner);
    Optional<Pg> findByIdAndOwner(long id, String owner);
    Optional<Pg> findByOwnerAndLabel(String owner, String label);
}
interface RoomRepository extends JpaRepository<Room, Long> {
    boolean existsByPgAndLabelStartingWithIgnoreCase(Pg pg, String prefix);
}
interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc(String owner);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select b from Bed b where b.id = :id")
    Optional<Bed> lockBed(long id);

    List<Bed> findByStatusAndRoomPgLocalityContainingIgnoreCaseAndRoomPgRentLessThanEqual(
            Status status, String locality, int maxRent);
}
