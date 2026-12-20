package workshop.staypg;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
class BoardController {
    private final BoardService service;

    BoardController(BoardService service) { this.service = service; }

    @GetMapping("/")
    String home(jakarta.servlet.http.HttpServletRequest request) {
        return request.isUserInRole("OWNER") ? "redirect:/owner/beds" : "resident";
    }

    @GetMapping("/owner/beds")
    String board(Principal principal, Model model) {
        model.addAttribute("groups", service.board(principal.getName()));
        model.addAttribute("statuses", Status.values());
        return "board";
    }

    @PostMapping("/owner/beds/{id}")
    String update(Principal principal, @PathVariable long id, @RequestParam Status status) {
        service.changeStatus(principal.getName(), id, status);
        return "redirect:/owner/beds";
    }
}
