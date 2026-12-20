package workshop.staypg;

import java.security.Principal;
import java.time.YearMonth;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
class RentController {
    private final RentService service;

    RentController(RentService service) { this.service = service; }

    @GetMapping("/owner/rent")
    String owner(@RequestParam(required = false) YearMonth month, Principal principal, Model model) {
        return page(month, principal, model, true);
    }

    @GetMapping("/resident/rent")
    String resident(@RequestParam(required = false) YearMonth month, Principal principal, Model model) {
        return page(month, principal, model, false);
    }

    private String page(YearMonth month, Principal principal, Model model, boolean owner) {
        var selected = month == null ? YearMonth.now() : month;
        model.addAttribute("month", selected);
        model.addAttribute("owner", owner);
        model.addAttribute("rows", service.rows(principal.getName(), selected, owner));
        return "rent";
    }

    @PostMapping("/owner/rent/{id}")
    String receive(@PathVariable long id, @RequestParam YearMonth month, Principal principal) {
        service.receive(principal.getName(), id, month);
        return "redirect:/owner/rent?month=" + month;
    }
}
