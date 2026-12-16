package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.service.AccountService;
import floopy.dev.cybercore.service.WalletService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class WalletController {
    public record TopUpRequest(@Min(1) @Max(1_000_000) int amount) {}
    public record Review(@NotNull Boolean approve) {}

    private final AccountService accounts;
    private final WalletService wallet;

    public WalletController(AccountService accounts, WalletService wallet) {
        this.accounts = accounts;
        this.wallet = wallet;
    }

    @PostMapping("/customer/top-ups")
    @ResponseStatus(HttpStatus.CREATED)
    public void request(Principal principal, @Valid @RequestBody TopUpRequest input) {
        wallet.request(accounts.find(principal.getName()), input.amount());
    }

    @PostMapping("/admin/top-ups/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void review(Principal principal, @PathVariable long id, @Valid @RequestBody Review input) {
        wallet.review(accounts.find(principal.getName()), id, input.approve());
    }
}
