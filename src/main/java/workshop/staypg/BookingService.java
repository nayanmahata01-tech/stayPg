package workshop.staypg;

import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static workshop.staypg.Booking.State.*;

class BookingConflict extends RuntimeException {
    BookingConflict(String message) { super(message); }
}

@Service
@Transactional
class BookingService {
    private final BedRepository beds;
    private final BookingRepository bookings;

    private final VacancyService events;
    BookingService(BedRepository beds, BookingRepository bookings, VacancyService events) {
        this.events=events;
        this.beds = beds;
        this.bookings = bookings;
    }

    private Bed lock(long id) {
        return beds.lockBed(id).orElseThrow(BookingService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    void request(long id, String applicant, LocalDate date) {
        Bed bed = lock(id);
        if (bed.room.pg.getPaused()) throw new BookingConflict("This listing is paused.");
        if (date.isBefore(LocalDate.now())) throw new BookingConflict("Choose today or a future move-in date.");
        if (bed.status != Status.Available || bed.room.pg.rent == null || bed.room.pg.deposit == null)
            throw new BookingConflict("This bed is no longer available for booking.");
        if (bookings.existsByBedAndApplicantAndState(bed, applicant, Pending))
            throw new BookingConflict("You already have a pending request for this bed.");
        bookings.save(new Booking(bed, applicant, date));
    }

    private Booking matching(Bed bed, long requestId) {
        return bookings.findById(requestId).filter(b -> b.bed.id.equals(bed.id))
                .orElseThrow(BookingService::missing);
    }

    private void requirePending(Booking booking) {
        if (booking.state != Pending)
            throw new BookingConflict("Request is already " + booking.state + ". "
                    + (booking.reason == null ? "" : booking.reason));
    }

    void cancel(long bedId, long id, String applicant) {
        Booking booking = matching(lock(bedId), id);
        if (!booking.applicant.equals(applicant)) throw missing();
        requirePending(booking);
        booking.state = Cancelled;
    }

    void checkIn(long bedId, long id, String owner) {
        Bed bed = lock(bedId);
        if (!bed.room.pg.owner.equals(owner)) throw missing();
        Booking booking = matching(bed, id);
        if (booking.checkedInAt != null) return;
        if (booking.state != Approved || bed.status != Status.Reserved)
            throw new BookingConflict("Check-in requires an approved booking holding a reserved bed.");
        booking.checkedInAt = java.time.LocalDateTime.now();
        bed.status = Status.Occupied;
    }

    void checkOut(long bedId, long id, String owner) {
        Bed bed = lock(bedId);
        if (!bed.room.pg.owner.equals(owner)) throw missing();
        Booking stay = matching(bed, id);
        if (stay.checkedOutAt != null) return;
        if (stay.state != Approved || stay.checkedInAt == null || bed.status != Status.Occupied)
            throw new BookingConflict("Checkout requires an active stay on this bed.");
        stay.checkedOutAt = java.time.LocalDateTime.now();
        bed.status = Status.Available;
        events.available(bed);
    }

    void decide(long bedId, long id, String owner, boolean approve) {
        Bed bed = lock(bedId);
        if (!bed.room.pg.owner.equals(owner)) throw missing();
        Booking booking = matching(bed, id);
        requirePending(booking);
        if (!approve) {
            booking.state = Declined;
            events.decision(booking);
            return;
        }
        if (bed.status != Status.Available) throw new BookingConflict("Bed is no longer available.");
        if (booking.moveIn.isBefore(LocalDate.now())) throw new BookingConflict("Move-in date has passed. Decline this request.");
        booking.state = Approved;
            events.decision(booking);
        bed.status = Status.Reserved;
        bookings.findByBedAndState(bed, Pending)
                .forEach(other -> { other.close("Bed reserved for another applicant."); events.decision(other); });
    }
}
