package workshop.staypg;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface BookingRepository extends JpaRepository<Booking, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select b from Booking b where b.id = :id and b.bed.room.pg.owner = :owner")
    java.util.Optional<Booking> lockOwnedBooking(long id, String owner);

    List<Booking> findByBedRoomPgOwnerAndStateAndCheckedInAtIsNullOrderByMoveIn(String owner, Booking.State state);
    List<Booking> findByBedRoomPgOwnerAndCheckedInAtIsNotNullAndCheckedOutAtIsNullOrderByBedRoomPgLabelAscBedRoomLabelAscBedLabelAsc(String owner);
    boolean existsByBedAndCheckedInAtIsNotNullAndCheckedOutAtIsNull(Bed bed);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select b from Booking b where b.id=:id and b.applicant=:resident")
    java.util.Optional<Booking> lockResidentBooking(long id,String resident);
    List<Booking> findByBedRoomPgOwnerAndCheckedInAtIsNotNullOrderByIdDesc(String owner);
    List<Booking> findByBedRoomPgOwnerAndCheckedOutAtIsNullAndPlannedDepartureIsNotNullOrderByPlannedDeparture(String owner);
    List<Booking> findByApplicantOrderByIdDesc(String applicant);
    List<Booking> findByBedRoomPgOwnerAndStateOrderById(String owner, Booking.State state);
    List<Booking> findByBedAndState(Bed bed, Booking.State state);
    boolean existsByBedAndStateAndCheckedInAtIsNull(Bed bed, Booking.State state);
    boolean existsByBedAndApplicantAndState(Bed bed, String applicant, Booking.State state);
}
