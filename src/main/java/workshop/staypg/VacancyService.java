package workshop.staypg;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional(propagation=Propagation.MANDATORY)
class VacancyService {
    private final InboxItemRepository inbox;
    private final WaitEntryRepository waiting;
    private final PgRepository properties;
    VacancyService(InboxItemRepository inbox,WaitEntryRepository waiting,PgRepository properties) {
        this.inbox=inbox; this.waiting=waiting; this.properties=properties;
    }
    void message(String recipient,String key,String text,String link) {
        var item=new InboxItem(); item.recipient=recipient; item.eventKey=key; item.message=text;
        item.link=link; item.createdAt=LocalDateTime.now(); inbox.save(item);
    }
    void decision(Booking b) {
        message(b.applicant,"booking-"+b.id,b.bed.label+" booking "+b.state,"/resident/bookings");
    }
    void available(Bed bed) {
        var pg=properties.lockPg(bed.room.pg.id).orElseThrow();
        if(pg.getPaused()) return;
        String event="vacancy-"+java.util.UUID.randomUUID();
        for(var entry:waiting.findByPg(pg)) {
            message(entry.resident,event,pg.label+": "+bed.label+" is available","/resident/pg/"+pg.id);
        }
    }
}
