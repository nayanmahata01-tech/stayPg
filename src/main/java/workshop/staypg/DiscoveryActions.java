package workshop.staypg;

import java.security.Principal;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller @Transactional
class DiscoveryActions {
    private final PgRepository pgs; private final BedRepository beds; private final WaitEntryRepository waiting;
    private final SavedPgRepository saved; private final ReviewRepository reviews; private final InboxItemRepository inbox;
    private final VacancyService events;
    DiscoveryActions(PgRepository pgs,BedRepository beds,WaitEntryRepository waiting,SavedPgRepository saved,
                     ReviewRepository reviews,InboxItemRepository inbox,VacancyService events) {
        this.pgs=pgs; this.beds=beds; this.waiting=waiting; this.saved=saved; this.reviews=reviews; this.inbox=inbox; this.events=events;
    }
    @GetMapping("/resident/directory") String directory(Model model) {
        model.addAttribute("properties",pgs.published()); return "directory";
    }
    public record Comparison(Pg pg,long vacancies,String rating) {}
    @GetMapping("/resident/compare") String compare(@RequestParam(defaultValue="") Set<Long> ids,Principal who,Model model) {
        if(ids.size()<2 || ids.size()>3) throw new BookingConflict("Select two or three saved PGs.");
        var rows=new ArrayList<Comparison>();
        for(var row:saved.findByResidentOrderByIdDesc(who.getName())) if(ids.contains(row.pg.id)) {
            var rating=reviews.findByStayBedRoomPgOrderByIdDesc(row.pg).stream().mapToInt(r->r.stars).average();
            rows.add(new Comparison(row.pg,beds.countByRoomPgAndStatus(row.pg,Status.Available),
                    rating.isPresent()?String.format(Locale.ROOT,"%.1f / 5",rating.getAsDouble()):"No reviews"));
        }
        if(rows.size()!=ids.size()) throw new ResponseStatusException(NOT_FOUND);
        model.addAttribute("rows",rows); return "compare";
    }
    @PostMapping("/resident/pg/{id}/waitlist") String waitlist(@PathVariable long id,Principal who,@RequestParam boolean join) {
        var pg=pgs.lockPg(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        var entry=waiting.findByPgAndResident(pg,who.getName());
        if(!join) entry.ifPresent(waiting::delete);
        else if(entry.isEmpty()) {
            if(pg.getPaused() || beds.countByRoomPgAndStatus(pg,Status.Available)>0) throw new BookingConflict("Waitlisting is available only for a full, published PG.");
            var row=new WaitEntry(); row.pg=pg; row.resident=who.getName(); waiting.save(row);
        }
        return "redirect:/resident/pg/"+id;
    }
    @PostMapping("/owner/pg/{id}/publication") String publish(@PathVariable long id, Principal who,@RequestParam boolean paused) {
        var pg=pgs.lockPg(id).filter(p->p.owner.equals(who.getName())).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(pg.getPaused()==paused) return "redirect:/owner/properties";
        pg.paused=paused;
        if(!paused) beds.findByRoomPgOrderByRoomLabelAscLabelAsc(pg).stream().filter(b->b.status==Status.Available).findFirst().ifPresent(events::available);
        return "redirect:/owner/properties";
    }
    @GetMapping("/notifications") String inbox(Principal who,Model model) {
        model.addAttribute("items",inbox.findByRecipientOrderByIdDesc(who.getName())); return "notifications";
    }
    @PostMapping("/notifications/{id}/read") String read(@PathVariable long id, Principal who) {
        var item=inbox.findById(id).filter(i->i.recipient.equals(who.getName())).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        item.seen=true; return "redirect:"+item.link;
    }
}
@ControllerAdvice
class InboxCount {
    private final InboxItemRepository items;
    InboxCount(InboxItemRepository items) { this.items=items; }
    @ModelAttribute("unreadCount") long unread(Principal who) {
        return who==null?0:items.countByRecipientAndSeenFalse(who.getName());
    }
}
