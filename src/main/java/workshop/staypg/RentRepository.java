package workshop.staypg;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.*;

interface RentRepository extends JpaRepository<RentPayment, Long> {
    List<RentPayment> findByBookingBedRoomPgAndReceivedAtGreaterThanEqualAndReceivedAtLessThan(Pg pg,LocalDateTime start,LocalDateTime end);
    List<RentPayment> findByBooking(Booking booking);
    boolean existsByBookingAndMonth(Booking booking, LocalDate month);

    String MONTHLY_ROWS = """
            select new workshop.staypg.RentRow(b, p.amount, p.receivedAt, p.id)
            from Booking b left join RentPayment p on p.booking = b and p.month = :month
            where b.checkedInAt < :end and (b.checkedOutAt is null or b.checkedOutAt > :start)
            """;
    String SORT = " order by b.bed.room.pg.label, b.bed.room.label, b.bed.label, b.id";

    @Query(MONTHLY_ROWS + " and b.bed.room.pg.owner = :owner" + SORT)
    List<RentRow> ownerRows(String owner, LocalDate month, LocalDateTime start, LocalDateTime end);

    @Query(MONTHLY_ROWS + " and b.applicant = :resident" + SORT)
    List<RentRow> residentRows(String resident, LocalDate month, LocalDateTime start, LocalDateTime end);
}
