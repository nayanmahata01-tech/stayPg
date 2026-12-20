package workshop.staypg;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
class BoardController {
    private final BoardService service;

    private final BookingRepository bookings;

    BoardController(BoardService service, BookingRepository bookings) {
        this.service = service;
        this.bookings = bookings;
    }

    @GetMapping("/owner/residents")
    String residents(Principal principal, Model model) {
        var groups = new java.util.LinkedHashMap<String, java.util.Map<String, java.util.List<Booking>>>();
        var residents = bookings.findByBedRoomPgOwnerAndCheckedInAtIsNotNullAndCheckedOutAtIsNullOrderByBedRoomPgLabelAscBedRoomLabelAscBedLabelAsc(principal.getName());
        for (var booking : residents) {
            var room = booking.bed.room;
            groups.computeIfAbsent(room.pg.label, pg -> new java.util.LinkedHashMap<>())
                    .computeIfAbsent(room.label, label -> new java.util.ArrayList<>()).add(booking);
        }
        model.addAttribute("groups", groups);
        return "residents";
    }

    @GetMapping("/")
    String home(jakarta.servlet.http.HttpServletRequest request) {
        return request.isUserInRole("OWNER") ? "redirect:/owner/beds" : "resident";
    }

    @GetMapping("/owner/beds")
    String board(Principal principal, Model model) {
        model.addAttribute("groups", service.board(principal.getName()));
        model.addAttribute("arrivals", bookings.findByBedRoomPgOwnerAndStateAndCheckedInAtIsNullOrderByMoveIn(
                principal.getName(), Booking.State.Approved));
        model.addAttribute("statuses", Status.values());
        return "board";
    }

    @PostMapping("/owner/beds/{id}")
    String update(Principal principal, @PathVariable long id, @RequestParam Status status) {
        service.changeStatus(principal.getName(), id, status);
        return "redirect:/owner/beds";
    }
}
