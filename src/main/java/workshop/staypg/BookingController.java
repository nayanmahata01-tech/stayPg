package workshop.staypg;

import java.security.Principal;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@ControllerAdvice
class BookingErrors {
    @ExceptionHandler(BookingConflict.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    String conflict(BookingConflict error, Model model) {
        model.addAttribute("message", error.getMessage());
        return "booking-conflict";
    }
}

@Controller
class BookingController {
    private final BedRepository beds;
    private final BookingRepository bookings;
    private final BookingService service;

    BookingController(BedRepository beds, BookingRepository bookings, BookingService service) {
        this.beds = beds;
        this.bookings = bookings;
        this.service = service;
    }

    @GetMapping("/resident/search")
    String search(@RequestParam(defaultValue = "") String locality, @RequestParam(required = false) Integer maxRent,
                  @RequestParam(required=false) Long sharing, @RequestParam(defaultValue="false") boolean wifi,
                  @RequestParam(defaultValue="false") boolean meals, @RequestParam(defaultValue="false") boolean laundry,
                  @RequestParam(defaultValue="false") boolean parking, Model model) {
        model.addAttribute("locality", locality);
        model.addAttribute("maxRent", maxRent);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("beds", beds.search(
                Status.Available, locality.strip(), maxRent == null ? Integer.MAX_VALUE : maxRent, sharing, wifi, meals, laundry, parking));
        return "search";
    }

    @PostMapping("/resident/beds/{bed}/request")
    String request(@PathVariable long bed, @RequestParam LocalDate moveIn, Principal principal) {
        service.request(bed, principal.getName(), moveIn);
        return "redirect:/resident/bookings";
    }

    @GetMapping("/resident/bookings")
    String mine(Principal principal, Model model) {
        model.addAttribute("requests", bookings.findByApplicantOrderByIdDesc(principal.getName()));
        model.addAttribute("owner", false);
        return "bookings";
    }

    @PostMapping("/resident/beds/{bed}/bookings/{id}/cancel")
    String cancel(@PathVariable long bed, @PathVariable long id, Principal principal) {
        service.cancel(bed, id, principal.getName());
        return "redirect:/resident/bookings";
    }

    @GetMapping("/owner/bookings")
    String pending(Principal principal, Model model) {
        model.addAttribute("requests", bookings.findByBedRoomPgOwnerAndStateOrderById(principal.getName(), Booking.State.Pending));
        model.addAttribute("owner", true);
        return "bookings";
    }

    @PostMapping("/owner/beds/{bed}/bookings/{id}")
    String decide(@PathVariable long bed, @PathVariable long id, @RequestParam Decision decision, Principal principal) {
        service.decide(bed, id, principal.getName(), decision == Decision.Approve);
        return "redirect:/owner/bookings";
    }
    @PostMapping("/owner/beds/{bed}/bookings/{id}/check-in")
    String checkIn(@PathVariable long bed, @PathVariable long id, Principal principal) {
        service.checkIn(bed, id, principal.getName());
        return "redirect:/owner/beds";
    }

    @PostMapping("/owner/beds/{bed}/bookings/{id}/check-out")
    String checkOut(@PathVariable long bed, @PathVariable long id, Principal principal) {
        service.checkOut(bed, id, principal.getName());
        return "redirect:/owner/residents";
    }

    enum Decision { Approve, Decline }
}
