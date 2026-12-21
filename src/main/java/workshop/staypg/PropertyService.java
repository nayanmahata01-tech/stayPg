package workshop.staypg;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
class PropertyService {
    private final PgRepository pgs;
    private final RoomRepository rooms;
    private final BedRepository beds;

    private final VacancyService events;
    PropertyService(PgRepository pgs, RoomRepository rooms, BedRepository beds, VacancyService events) {
        this.events=events;
        this.pgs = pgs;
        this.rooms = rooms;
        this.beds = beds;
    }

    Pg owned(String owner, long id) {
        return pgs.findByIdAndOwner(id, owner).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @Transactional
    Pg create(String owner, ListingForm form) {
        Pg pg = new Pg(form.name().strip(), owner, null);
        pg.locality = form.locality().strip();
        pg.rent = form.rent();
        pg.deposit = form.deposit();
        pgs.save(pg);
        addBeds(pg, form);
        return pg;
    }

    @Transactional
    void addRoom(String owner, long id, ListingForm form) {
        Pg pg = owned(owner, id);
        String number = form.roomNumber().strip();
        // Earlier rooms include their sharing description in the label.
        if (rooms.existsByPgAndLabelStartingWithIgnoreCase(pg, number + " - "))
            throw new DuplicateRoom();
        addBeds(pg, form);
    }

    static class DuplicateRoom extends RuntimeException {}

    private void addBeds(Pg pg, ListingForm form) {
        String number = form.roomNumber().strip();
        Room room = rooms.save(new Room(number, pg));
        for (int i = 1; i <= form.capacity(); i++) {
            var bed = beds.save(new Bed(number + "-" + suffix(i), room, Status.Available));
            if (i == 1) events.available(bed);
        }
    }

    private static String suffix(int index) {
        StringBuilder letters = new StringBuilder();
        while (index > 0) {
            --index;
            letters.append((char) ('A' + index % 26));
            index /= 26;
        }
        return letters.reverse().toString();
    }
}
