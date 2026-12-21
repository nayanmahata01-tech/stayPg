package workshop.staypg;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller @Transactional
class StaySupportController {
    private final BookingRepository bookings;
    private final PgRepository pgs;
    private final TicketRepository tickets;
    private final NoticeRepository notices;
    StaySupportController(BookingRepository bookings,PgRepository pgs,TicketRepository tickets,NoticeRepository notices) {
        this.bookings=bookings; this.pgs=pgs; this.tickets=tickets; this.notices=notices;
    }
    @GetMapping("/resident/maintenance") String mine(Principal who,Model model) {
        model.addAttribute("owner",false);
        model.addAttribute("activeStays",bookings.findByApplicantOrderByIdDesc(who.getName()).stream()
                .filter(b->b.checkedInAt!=null && b.checkedOutAt==null).toList());
        model.addAttribute("tickets",tickets.findByStayApplicantOrderByIdDesc(who.getName())); return "maintenance";
    }
    @PostMapping("/resident/maintenance") String report(@RequestParam long stay,Principal who,@RequestParam String category,
            @RequestParam String title,@RequestParam String description) {
        var booking=bookings.lockResidentBooking(stay,who.getName()).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(booking.checkedInAt==null || booking.checkedOutAt!=null) throw new BookingConflict("This stay is not active.");
        if(category.isBlank() || category.length()>100 || title.isBlank() || title.length()>255 || description.isBlank() || description.length()>2000)
            throw new BookingConflict("Enter a category, title and description within the displayed limits.");
        var ticket=new Ticket(); ticket.stay=booking; ticket.category=category; ticket.title=title;
        ticket.description=description; ticket.status="Open"; tickets.save(ticket);
        return "redirect:/resident/maintenance";
    }
    @GetMapping("/owner/maintenance") String queue(Principal who,Model model) {
        model.addAttribute("owner",true); model.addAttribute("tickets",tickets.findByStayBedRoomPgOwnerOrderByIdDesc(who.getName())); return "maintenance";
    }
    @PostMapping("/owner/maintenance/{id}") String advance(@PathVariable long id,Principal who,@RequestParam String target,@RequestParam(defaultValue="") String note) {
        var ticket=tickets.lockOwned(id,who.getName()).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(ticket.status.equals("Open") && target.equals("In progress")) ticket.status=target;
        else if(ticket.status.equals("In progress") && target.equals("Resolved") && !note.isBlank() && note.length()<=2000) {
            ticket.status=target; ticket.resolution=note;
        } else throw new BookingConflict("Refresh the ticket and supply a resolution note when resolving it.");
        return "redirect:/owner/maintenance";
    }
    @GetMapping("/resident/notices") String read(Principal who,Model model) {
        model.addAttribute("owner",false); model.addAttribute("notices",notices.visible(who.getName())); return "notices";
    }
    @GetMapping("/owner/notices") String board(Principal who,Model model) {
        model.addAttribute("owner",true); model.addAttribute("properties",pgs.findByOwnerOrderByLabel(who.getName()));
        model.addAttribute("notices",notices.findByPgOwnerOrderByIdDesc(who.getName())); return "notices";
    }
    @PostMapping("/owner/notices") String publish(@RequestParam long pg,Principal who,@RequestParam String message) {
        var property=pgs.findByIdAndOwner(pg,who.getName()).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(message.isBlank() || message.length()>2000) throw new BookingConflict("Enter a notice of up to 2000 characters.");
        var notice=new Notice(); notice.pg=property; notice.message=message; notice.active=true; notices.save(notice); return "redirect:/owner/notices";
    }
    @PostMapping("/owner/notices/{id}/expire") String expire(@PathVariable long id,Principal who) {
        var n=notices.findById(id).filter(v->v.pg.owner.equals(who.getName())).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        n.active=false; return "redirect:/owner/notices";
    }
}
