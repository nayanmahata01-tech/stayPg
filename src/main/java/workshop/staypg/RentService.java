package workshop.staypg;

import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
class RentService {
    private final BookingRepository bookings;
    private final RentRepository payments;

    RentService(BookingRepository bookings, RentRepository payments) {
        this.bookings = bookings;
        this.payments = payments;
    }

    @Transactional(readOnly = true)
    List<RentRow> rows(String username, YearMonth month, boolean owner) {
        if (month.isAfter(YearMonth.now())) return List.of();
        var first = month.atDay(1);
        var start = first.atStartOfDay();
        var end = start.plusMonths(1);
        return owner ? payments.ownerRows(username, first, start, end)
                : payments.residentRows(username, first, start, end);
    }

    @Transactional
    void receive(String owner, long id, YearMonth month) {
        var stay = bookings.lockOwnedBooking(id, owner)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        var first = month.atDay(1);
        var start = first.atStartOfDay();
        if (month.isAfter(YearMonth.now()) || stay.checkedInAt == null
                || !stay.checkedInAt.isBefore(start.plusMonths(1))
                || (stay.checkedOutAt != null && !stay.checkedOutAt.isAfter(start)))
            throw new BookingConflict("This stay did not occupy the bed in the selected month.");
        if (!payments.existsByBookingAndMonth(stay, first))
            payments.save(new RentPayment(stay, first));
    }
}
