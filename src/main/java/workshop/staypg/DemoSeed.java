package workshop.staypg;

import org.springframework.boot.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class DemoSeed implements ApplicationRunner {
    private final PgRepository pgs;
    private final RoomRepository rooms;
    private final BedRepository beds;

    DemoSeed(PgRepository pgs, RoomRepository rooms, BedRepository beds) {
        this.pgs = pgs;
        this.rooms = rooms;
        this.beds = beds;
    }

    private void configure(Pg pg) {
        if (pg.locality == null) pg.locality = "Indiranagar";
        if (pg.rent == null) pg.rent = 8000;
        if (pg.deposit == null) pg.deposit = 5000;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var existing = pgs.findByOwnerAndLabel("owner", "Garden PG");
        if (existing.isPresent()) {
            configure(existing.get());
            return;
        }
        Pg pg = pgs.save(new Pg("Garden PG", "owner", "Bengaluru"));
        configure(pg);
        Room room = rooms.save(new Room("101 - Triple sharing", pg));
        beds.save(new Bed("101-A", room, Status.Occupied));
        beds.save(new Bed("101-B", room, Status.Occupied));
        beds.save(new Bed("101-C", room, Status.Available));
    }
}
