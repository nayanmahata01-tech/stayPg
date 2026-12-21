package workshop.staypg;

import java.security.Principal;
import java.time.YearMonth;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
class AccountsController {
    private final StayAccounts accounts; private final BookingRepository bookings; private final PgRepository pgs;
    AccountsController(StayAccounts accounts,BookingRepository bookings,PgRepository pgs) { this.accounts=accounts; this.bookings=bookings; this.pgs=pgs; }
    @GetMapping("/owner/accounts") String list(Principal who,Model model) {
        model.addAttribute("departures",bookings.findByBedRoomPgOwnerAndCheckedOutAtIsNullAndPlannedDepartureIsNotNullOrderByPlannedDeparture(who.getName()));
        model.addAttribute("stays",bookings.findByBedRoomPgOwnerAndCheckedInAtIsNotNullOrderByIdDesc(who.getName()));
        model.addAttribute("properties",pgs.findByOwnerOrderByLabel(who.getName())); model.addAttribute("month",YearMonth.now()); return "owner-accounts";
    }
    @GetMapping("/stays/{id}/account") String show(@PathVariable long id,Principal who,HttpServletRequest req,Model model) {
        boolean owner=req.isUserInRole("OWNER");
        model.addAttribute("a",accounts.statement(id,who.getName(),owner)); model.addAttribute("owner",owner);
        model.addAttribute("token",UUID.randomUUID()); model.addAttribute("month",YearMonth.now()); return "stay-account";
    }
    @PostMapping("/owner/stays/{id}/collect") String collect(@PathVariable long id,Principal who,@RequestParam int amount,@RequestParam UUID token) {
        accounts.collect(id,who.getName(),amount,token); return back(id);
    }
    @PostMapping("/owner/stays/{id}/settlement-preview") String preview(@PathVariable long id,Principal who,@RequestParam String items,Model model) {
        model.addAttribute("calc",accounts.calculate(id,who.getName(),items)); model.addAttribute("id",id); return "settlement";
    }
    @PostMapping("/owner/stays/{id}/settle") String settle(@PathVariable long id,Principal who,@RequestParam String items,@RequestParam long expected) {
        accounts.settle(id,who.getName(),items,expected); return back(id);
    }
    @PostMapping("/owner/stays/{id}/utilities") String charge(@PathVariable long id,Principal who,@RequestParam StayAccounts.Category category,
            @RequestParam YearMonth period,@RequestParam int amount,@RequestParam String description,@RequestParam UUID token) {
        accounts.charge(id,who.getName(),category,period,amount,description,token); return back(id);
    }
    @PostMapping("/owner/stays/{id}/utilities/{bill}/paid") String paid(@PathVariable long id,@PathVariable long bill,Principal who) {
        accounts.paid(id,bill,who.getName()); return back(id);
    }
    private String back(long id) { return "redirect:/stays/"+id+"/account"; }
}
