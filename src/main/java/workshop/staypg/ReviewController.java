package workshop.staypg;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller @Transactional
class ReviewController {
    private final BookingRepository bookings;
    private final ReviewRepository reviews;
    ReviewController(BookingRepository bookings,ReviewRepository reviews) { this.bookings=bookings; this.reviews=reviews; }
    private Booking completed(long id,Principal who) {
        var stay=bookings.lockResidentBooking(id,who.getName()).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
        if(stay.checkedOutAt==null) throw new BookingConflict("Reviews are available after checkout.");
        return stay;
    }
    @GetMapping("/resident/bookings/{id}/review") String form(@PathVariable long id,Principal who,Model model) {
        var stay=completed(id,who); model.addAttribute("stay",stay);
        model.addAttribute("review",reviews.findByStay(stay).orElseGet(Review::new)); return "review";
    }
    @PostMapping("/resident/bookings/{id}/review") String save(@PathVariable long id,Principal who,@RequestParam int stars,@RequestParam(defaultValue="") String comment) {
        var stay=completed(id,who);
        if(stars<1 || stars>5 || comment.length()>2000) throw new BookingConflict("Choose 1 to 5 stars and up to 2000 characters.");
        var review=reviews.findByStay(stay).orElseGet(Review::new); review.stay=stay; review.stars=stars; review.comment=comment;
        reviews.save(review); return "redirect:/resident/pg/"+stay.bed.room.pg.id;
    }
}
