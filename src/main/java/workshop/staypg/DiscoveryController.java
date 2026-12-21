package workshop.staypg;

import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Controller
@Transactional
class DiscoveryController {
    private final PgRepository pgs;
    private final BedRepository beds;
    private final SavedPgRepository saved;
    private final VisitRepository visits;
    private final ReviewRepository reviews;
    private final PhotoRepository photos;
    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private final VacancyService events;
    private final WaitEntryRepository waitEntries;
    DiscoveryController(PgRepository pgs, BedRepository beds, SavedPgRepository saved, VisitRepository visits, PhotoRepository photos,ReviewRepository reviews, VacancyService events, WaitEntryRepository waitEntries) {
        this.waitEntries=waitEntries;
        this.events=events;
        this.reviews=reviews;
        this.pgs=pgs; this.beds=beds; this.saved=saved; this.visits=visits; this.photos=photos;
    }
    private Pg pg(long id) { return pgs.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND)); }
    private String detail(Pg pg, Model model, boolean owner) {
        var ratings=reviews.findByStayBedRoomPgOrderByIdDesc(pg);
        model.addAttribute("reviews",ratings);
        model.addAttribute("average",ratings.stream().mapToInt(r->r.stars).average().orElse(0));
        model.addAttribute("pg",pg);
        model.addAttribute("owner",owner);
        model.addAttribute("photos",photos.findByPgOrderByPositionAscIdAsc(pg));
        var rooms = new LinkedHashMap<String,List<Bed>>();
        for (var bed : beds.findByRoomPgOrderByRoomLabelAscLabelAsc(pg))
            rooms.computeIfAbsent(bed.room.label,k->new ArrayList<>()).add(bed);
        model.addAttribute("rooms",rooms);
        return "pg-details";
    }
    @GetMapping("/resident/pg/{id}") String view(@PathVariable long id, Principal who, Model model) {
        var property=pg(id);
        model.addAttribute("vacancies",beds.countByRoomPgAndStatus(property,Status.Available));
        model.addAttribute("waiting",waitEntries.findByPgAndResident(property,who.getName()).isPresent());
        return detail(property,model,false);
    }
    @GetMapping("/owner/pg/{id}") String edit(@PathVariable long id, Principal who, Model model) {
        return detail(pgs.findByIdAndOwner(id,who.getName()).orElseThrow(()->new ResponseStatusException(NOT_FOUND)),model,true);
    }
    @PostMapping("/owner/pg/{id}/details")
    String update(@PathVariable long id, Principal who,@RequestParam String address,@RequestParam String landmark,
                  @RequestParam String description,@RequestParam String houseRules,
                  @RequestParam(required=false) String locality,@RequestParam(required=false) Integer rent,
                  @RequestParam(required=false) Integer deposit,@RequestParam(defaultValue="false") boolean wifi,
                  @RequestParam(defaultValue="false") boolean meals,@RequestParam(defaultValue="false") boolean laundry,@RequestParam(defaultValue="false") boolean parking) {
        var pg=pgs.findByIdAndOwner(id,who.getName()).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(address.length()>255 || landmark.length()>255 || description.length()>2000 || houseRules.length()>2000)
            throw new BookingConflict("Address and landmark allow 255 characters; description and rules allow 2000.");
        if(locality!=null && (locality.isBlank() || locality.length()>255))
            throw new BookingConflict("Enter a locality of 1 to 255 characters.");
        if(rent!=null && rent<1) throw new BookingConflict("Monthly rent must be positive.");
        if(deposit!=null && deposit<0) throw new BookingConflict("Refundable deposit cannot be negative.");
        if(locality!=null) pg.locality=locality.strip();
        if(rent!=null) pg.rent=rent;
        if(deposit!=null) pg.deposit=deposit;
        pg.address=address.strip(); pg.landmark=landmark.strip(); pg.description=description.strip(); pg.houseRules=houseRules.strip();
        pg.wifi=wifi; pg.meals=meals; pg.laundry=laundry; pg.parking=parking;
        return "redirect:/owner/pg/"+id;
    }
    @PostMapping("/resident/pg/{id}/save")
    String save(@PathVariable long id, Principal who,@RequestParam(defaultValue="true") boolean keep) {
        var pg=pgs.lockPg(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(keep && pg.getPaused()) throw new BookingConflict("This listing is paused.");
        var prior=saved.findByPgAndResident(pg,who.getName());
        if(!keep) prior.ifPresent(saved::delete);
        else if(prior.isEmpty()) {
            var row=new SavedPg(); row.pg=pg; row.resident=who.getName(); saved.save(row);
        }
        return "redirect:/resident/saved";
    }
    @GetMapping("/resident/saved") String saved(Principal who,Model model) {
        var availability=new LinkedHashMap<Pg,Long>();
        for(var row:saved.findByResidentOrderByIdDesc(who.getName()))
            availability.put(row.pg,beds.countByRoomPgAndStatus(row.pg,Status.Available));
        model.addAttribute("availability",availability); return "saved";
    }
    @PostMapping("/resident/pg/{id}/visit")
    String request(@PathVariable long id, Principal who,@RequestParam LocalDateTime slot) {
        var pg=pgs.lockPg(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(pg.getPaused()) throw new BookingConflict("This listing is paused.");
        if(!slot.isAfter(LocalDateTime.now(INDIA))) throw new BookingConflict("Choose a future visit time in India.");
        if(visits.existsByPgAndResidentAndSlotAndStatusIn(pg,who.getName(),slot,List.of("Requested","Confirmed")))
            throw new BookingConflict("You already requested this slot.");
        var visit=new Visit(); visit.pg=pg; visit.resident=who.getName(); visit.slot=slot; visit.status="Requested"; visits.save(visit);
        return "redirect:/resident/visits";
    }
    @GetMapping("/resident/visits") String mine(Principal who,Model model) {
        model.addAttribute("visits",visits.findByResidentOrderBySlotDesc(who.getName())); model.addAttribute("owner",false); return "visits";
    }
    @GetMapping("/owner/visits") String incoming(Principal who,Model model) {
        model.addAttribute("visits",visits.findByPgOwnerOrderBySlotDesc(who.getName())); model.addAttribute("owner",true); return "visits";
    }
    @PostMapping("/resident/visits/{id}/cancel") String cancel(@PathVariable long id,Principal who) {
        var v=visits.lockVisit(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(!v.resident.equals(who.getName())) throw new ResponseStatusException(NOT_FOUND);
        if(!v.slot.isAfter(LocalDateTime.now(INDIA)) || !List.of("Requested","Confirmed").contains(v.status))
            throw new BookingConflict("Only upcoming active visits can be cancelled.");
        v.status="Cancelled"; return "redirect:/resident/visits";
    }
    @PostMapping("/owner/visits/{id}") String decide(@PathVariable long id,Principal who,@RequestParam boolean confirm) {
        var v=visits.lockVisit(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(!v.pg.owner.equals(who.getName())) throw new ResponseStatusException(NOT_FOUND);
        if(!v.status.equals("Requested") || !v.slot.isAfter(LocalDateTime.now(INDIA))) throw new BookingConflict("This visit is no longer pending.");
        v.status=confirm?"Confirmed":"Declined";
        events.message(v.resident,"visit-"+v.id,v.pg.label+" visit "+v.status,"/resident/visits"); return "redirect:/owner/visits";
    }
}
