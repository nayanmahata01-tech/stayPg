package workshop.staypg;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByBedRoomPgOwnerAndStateAndCheckedInAtIsNullOrderByMoveIn(String owner, Booking.State state);
    List<Booking> findByBedRoomPgOwnerAndCheckedInAtIsNotNullAndCheckedOutAtIsNullOrderByBedRoomPgLabelAscBedRoomLabelAscBedLabelAsc(String owner);
    boolean existsByBedAndCheckedInAtIsNotNullAndCheckedOutAtIsNull(Bed bed);
    List<Booking> findByApplicantOrderByIdDesc(String applicant);
    List<Booking> findByBedRoomPgOwnerAndStateOrderById(String owner, Booking.State state);
    List<Booking> findByBedAndState(Bed bed, Booking.State state);
    boolean existsByBedAndStateAndCheckedInAtIsNull(Bed bed, Booking.State state);
    boolean existsByBedAndApplicantAndState(Bed bed, String applicant, Booking.State state);
}
