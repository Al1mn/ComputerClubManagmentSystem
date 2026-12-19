package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dao.Registration;
import floopy.dev.cybercore.dao.SessionResponse;
import floopy.dev.cybercore.service.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AccountService accounts;

    public AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/session")
    public SessionResponse session(Principal principal, CsrfToken csrf) {
        if (principal == null) return new SessionResponse(csrf.getToken(), null);
        var user = accounts.find(principal.getName());
        return new SessionResponse(csrf.getToken(),
                new SessionResponse.User(user.getName(), user.getEmail(), user.isAdmin()));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody Registration input) {
        accounts.register(input);
    }
}
