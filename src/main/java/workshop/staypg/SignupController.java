package workshop.staypg;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
class SignupController {
    private final AccountRepository accounts;
    private final BCryptPasswordEncoder encoder;
    SignupController(AccountRepository accounts, BCryptPasswordEncoder encoder) {
        this.accounts = accounts;
        this.encoder = encoder;
    }
    @GetMapping("/login") String login() { return "login"; }
    @GetMapping("/signup") String signup() { return "signup"; }
    @PostMapping("/signup")
    String register(@RequestParam String username, @RequestParam String password,
                    @RequestParam Account.Role role, Model model) {
        model.addAttribute("username", username);
        model.addAttribute("role", role.name());
        if (!username.matches("[a-z0-9_-]{3,40}"))
            model.addAttribute("nameError", "Use 3 to 40 lowercase letters, digits, underscores or hyphens.");
        if (password.length() < 8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            model.addAttribute("passwordError", "Use at least 8 characters and at most 72 UTF-8 bytes.");
        if (model.containsAttribute("nameError") || model.containsAttribute("passwordError")) return "signup";
        try {
            accounts.saveAndFlush(new Account(username, encoder.encode(password), role));
        } catch (DataIntegrityViolationException duplicate) {
            model.addAttribute("nameError", "This username is already registered.");
            return "signup";
        }
        return "redirect:/login?registered";
    }
}
