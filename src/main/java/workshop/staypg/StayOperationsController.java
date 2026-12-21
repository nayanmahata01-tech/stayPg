package workshop.staypg;

import java.security.Principal;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller
class StayOperationsController {
    private final StayOperations service; private final BedRepository beds; private final StayTransferRepository transfers;
    private final ChecklistRevisionRepository checklists;
    StayOperationsController(StayOperations service,BedRepository beds,StayTransferRepository transfers,ChecklistRevisionRepository checklists) {
        this.service=service; this.beds=beds; this.transfers=transfers; this.checklists=checklists;
    }
    @GetMapping("/stays/{id}") String show(@PathVariable long id,Principal who,HttpServletRequest req,Model model) {
        boolean owner=req.isUserInRole("OWNER"); var stay=service.access(id,who.getName(),owner);
        model.addAttribute("stay",stay); model.addAttribute("owner",owner);
        model.addAttribute("targets",beds.findByRoomPgOrderByRoomLabelAscLabelAsc(stay.bed.room.pg).stream().filter(b->b.status==Status.Available).toList());
        model.addAttribute("versions",checklists.findByStayOrderByIdDesc(stay)); model.addAttribute("moves",transfers.findByStayOrderByIdDesc(stay));
        return "stay-operations";
    }
    @PostMapping("/stays/{id}/checklist") String revise(@PathVariable long id,Principal who,HttpServletRequest req,
            @RequestParam(defaultValue="false") boolean keys,@RequestParam String furniture,@RequestParam(required=false) Long meter,@RequestParam String notes) {
        service.revise(id,who.getName(),req.isUserInRole("OWNER"),keys,furniture,meter,notes); return "redirect:/stays/"+id;
    }
    @PostMapping("/stays/{id}/ack/{version}") String ack(@PathVariable long id,@PathVariable long version,Principal who,HttpServletRequest req) {
        service.acknowledge(id,version,who.getName(),req.isUserInRole("OWNER")); return "redirect:/stays/"+id;
    }
    @PostMapping("/resident/stays/{id}/departure") String departure(@PathVariable long id,Principal who,@RequestParam(required=false) LocalDate date) {
        service.departure(id,who.getName(),date); return "redirect:/stays/"+id;
    }
    @GetMapping("/owner/stays/{id}/transfer") String preview(@PathVariable long id,Principal who,@RequestParam long target,Model model) {
        var stay=service.access(id,who.getName(),true); var bed=beds.findById(target).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        StayOperations.eligible(stay,stay.bed,bed); model.addAttribute("stay",stay); model.addAttribute("target",bed);
        model.addAttribute("token",UUID.randomUUID()); return "transfer";
    }
    @PostMapping("/owner/stays/{id}/transfer") String transfer(@PathVariable long id,Principal who,@RequestParam long source,@RequestParam long target,@RequestParam UUID token) {
        service.transfer(id,who.getName(),source,target,token); return "redirect:/stays/"+id;
    }
}
