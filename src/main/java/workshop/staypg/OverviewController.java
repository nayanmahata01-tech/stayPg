package workshop.staypg;

import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
class OverviewController {
    private final PgRepository pgs;
    private final BedRepository beds;
    private final BookingRepository bookings;
    private final VisitRepository visits;
    private final TicketRepository tickets;
    private final RentService rent;
    OverviewController(PgRepository pgs,BedRepository beds,BookingRepository bookings,VisitRepository visits,TicketRepository tickets,RentService rent) {
        this.pgs=pgs; this.beds=beds; this.bookings=bookings; this.visits=visits; this.tickets=tickets; this.rent=rent;
    }
    @GetMapping("/owner/overview") @Transactional(readOnly=true)
    String overview(@RequestParam(required=false) Long pg,@RequestParam(required=false) YearMonth month, Principal who,Model model) {
        String owner=who.getName();
        if(pg!=null && pgs.findByIdAndOwner(pg,owner).isEmpty())
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        var selected=month==null?YearMonth.now():month;
        model.addAttribute("properties",pgs.findByOwnerOrderByLabel(owner));
        model.addAttribute("selected",pg); model.addAttribute("month",selected);
        var groups=new EnumMap<Status,List<Bed>>(Status.class);
        for(var status:Status.values()) groups.put(status,new ArrayList<>());
        for(var bed:beds.findByRoomPgOwnerOrderByRoomPgLabelAscRoomLabelAscLabelAsc(owner))
            if(matches(bed.room.pg,pg)) groups.get(bed.status).add(bed);
        model.addAttribute("groups",groups);
        model.addAttribute("pending",bookings.findByBedRoomPgOwnerAndStateOrderById(owner,Booking.State.Pending)
                .stream().filter(b->matches(b.bed.room.pg,pg)).toList());
        var now=LocalDateTime.now(DiscoveryController.INDIA);
        model.addAttribute("upcoming",visits.findByPgOwnerOrderBySlotDesc(owner).stream()
                .filter(v->matches(v.pg,pg)&&v.status.equals("Confirmed")&&v.slot.isAfter(now)).toList());
        model.addAttribute("open",tickets.findByStayBedRoomPgOwnerOrderByIdDesc(owner).stream()
                .filter(t->matches(t.stay.bed.room.pg,pg)&&!t.status.equals("Resolved")).toList());
        var rows=rent.rows(owner,selected,true).stream().filter(r->matches(r.stay().bed.room.pg,pg)).toList();
        model.addAttribute("rows",rows);
        model.addAttribute("received",rows.stream().filter(r->r.receivedAt()!=null).mapToLong(RentRow::amount).sum());
        model.addAttribute("due",rows.stream().filter(r->r.receivedAt()==null).mapToLong(RentRow::amount).sum());
        return "overview";
    }
    private boolean matches(Pg property,Long selected) { return selected==null || selected.equals(property.id); }
}
