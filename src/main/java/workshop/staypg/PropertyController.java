package workshop.staypg;

import java.security.Principal;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/owner/properties")
class PropertyController {
    private final PgRepository pgs;
    private final PropertyService service;

    PropertyController(PgRepository pgs, PropertyService service) {
        this.pgs = pgs;
        this.service = service;
    }

    @GetMapping
    String list(Principal principal, Model model) {
        model.addAttribute("properties", pgs.findByOwnerOrderByLabel(principal.getName()));
        return "properties";
    }

    @GetMapping("/new")
    String form(@ModelAttribute("form") ListingForm form) { return "listing"; }

    @PostMapping
    String create(@ModelAttribute("form") ListingForm form, BindingResult errors, Principal principal) {
        form.validate(true, errors);
        if (errors.hasErrors()) return "listing";
        try {
            Pg pg = service.create(principal.getName(), form);
            return "redirect:/owner/properties#pg-" + pg.id;
        } catch (DataIntegrityViolationException duplicate) {
            errors.rejectValue("name", "duplicate", "You already have a PG with this name.");
            return "listing";
        }
    }

    @GetMapping("/{id}/rooms")
    String room(@PathVariable long id, Principal principal, @ModelAttribute("form") ListingForm form, Model model) {
        model.addAttribute("property", service.owned(principal.getName(), id));
        return "listing";
    }

    @PostMapping("/{id}/rooms")
    String addRoom(@PathVariable long id, Principal principal, @ModelAttribute("form") ListingForm form,
                   BindingResult errors, Model model) {
        model.addAttribute("property", service.owned(principal.getName(), id));
        form.validate(false, errors);
        if (!errors.hasErrors()) {
            try {
                service.addRoom(principal.getName(), id, form);
                return "redirect:/owner/properties#pg-" + id;
            } catch (PropertyService.DuplicateRoom | DataIntegrityViolationException duplicate) {
                errors.rejectValue("roomNumber", "duplicate", "This room number already exists in this PG.");
            }
        }
        return "listing";
    }
}
