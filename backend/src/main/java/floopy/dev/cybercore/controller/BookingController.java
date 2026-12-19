package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dao.BookingRequest;
import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.service.AccountService;
import floopy.dev.cybercore.service.BookingService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final AccountService accounts;
    private final BookingService bookings;

    public BookingController(AccountService accounts, BookingService bookings) {
        this.accounts = accounts;
        this.bookings = bookings;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void reserve(Principal principal, @Valid @RequestBody BookingRequest request) {
        var actor = accounts.find(principal.getName());
        if (actor.isAdmin() && (request.email() == null || request.email().isBlank())) {
            throw new ClubException("Укажите почту клиента.");
        }
        var customer = actor.isAdmin() ? accounts.find(request.email()) : actor;
        bookings.reserve(customer, request.computerId(), request.start(), request.minutes());
    }

    @PostMapping("/{id}/{action}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(Principal principal, @PathVariable long id, @PathVariable BookingService.Action action) {
        bookings.change(accounts.find(principal.getName()), id, action);
    }
}
