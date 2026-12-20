package workshop.staypg;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BoardService {
    private final PgRepository pgs;
    private final BookingRepository bookings;
    private final BedRepository beds;

    BoardService(PgRepository pgs, BedRepository beds, BookingRepository bookings) {
        this.bookings = bookings;
        this.pgs = pgs;
        this.beds = beds;
    }

    @Transactional(readOnly = true)
    public Map<Pg, Map<Room, List<Bed>>> board(String owner) {
        Map<Pg, Map<Room, List<Bed>>> groups = new LinkedHashMap<>();
        for (Pg pg : pgs.findByOwnerOrderByLabel(owner)) {
            groups.put(pg, new LinkedHashMap<>());
        }
        for (Bed bed : beds.findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc(owner)) {
            groups.get(bed.room.pg).computeIfAbsent(bed.room, room -> new ArrayList<>()).add(bed);
        }
        return groups;
    }

    @Transactional
    public void changeStatus(String owner, long id, Status status) {
        Bed bed = beds.lockBed(id).filter(b -> b.room.pg.owner.equals(owner))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (bookings.existsByBedAndCheckedInAtIsNotNullAndCheckedOutAtIsNull(bed))
            throw new BookingConflict("This bed has a checked-in resident.");
        if (status != Status.Reserved && bookings.existsByBedAndStateAndCheckedInAtIsNull(bed, Booking.State.Approved))
            throw new BookingConflict("An approved booking reserves this bed.");
        bed.status = status;
        if (status != Status.Available)
            bookings.findByBedAndState(bed, Booking.State.Pending)
                    .forEach(request -> request.close("Bed is no longer available."));
    }
}
