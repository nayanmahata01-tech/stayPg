package workshop.staypg;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PgRepository extends JpaRepository<Pg, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Pg p where p.id=:id")
    Optional<Pg> lockPg(long id);
    @org.springframework.data.jpa.repository.Query("select p from Pg p where coalesce(p.paused,false)=false order by p.label")
    List<Pg> published();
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
    List<Bed> findByRoomPgOrderByRoomLabelAscLabelAsc(Pg pg);
    long countByRoomPgAndStatus(Pg pg, Status status);
    @org.springframework.data.jpa.repository.Query("""
        select b from Bed b where coalesce(b.room.pg.paused,false)=false and b.status = :status and lower(b.room.pg.locality) like lower(concat('%', :locality, '%'))
        and b.room.pg.rent <= :budget and (:sharing is null or
        (select count(s) from Bed s where s.room=b.room)=:sharing)
        and (:wifi=false or b.room.pg.wifi=true) and (:meals=false or b.room.pg.meals=true)
        and (:laundry=false or b.room.pg.laundry=true) and (:parking=false or b.room.pg.parking=true)
        order by b.room.pg.label,b.room.label,b.label
        """)
    List<Bed> search(Status status,String locality,int budget,Long sharing,boolean wifi,boolean meals,boolean laundry,boolean parking);

    List<Bed> findByStatusAndRoomPgLocalityContainingIgnoreCaseAndRoomPgRentLessThanEqual(
            Status status, String locality, int maxRent);
}
