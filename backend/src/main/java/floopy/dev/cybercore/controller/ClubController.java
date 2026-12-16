package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.service.BookingService;
import floopy.dev.cybercore.service.DashboardService;
import floopy.dev.cybercore.service.FloorService;
import floopy.dev.cybercore.service.WalletService;
import java.security.Principal;
import java.time.LocalDateTime;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ClubController {
    private final AccountRepository accounts;
    private final DashboardService dashboard;
    private final BookingService bookings;
    private final FloorService floor;
    private final WalletService wallet;

    public ClubController(AccountRepository accounts, DashboardService dashboard, BookingService bookings,
                   FloorService floor, WalletService wallet) {
        this.accounts = accounts;
        this.dashboard = dashboard;
        this.bookings = bookings;
        this.floor = floor;
        this.wallet = wallet;
    }

    private Account viewer(Principal principal) {
        return accounts.findByEmail(principal.getName()).orElseThrow(ClubException::missing);
    }

    @GetMapping("/")
    String home(Principal principal, @RequestParam(defaultValue = "0") int page, Model model) {
        var account = viewer(principal);
        page = Math.clamp(page, 0, 100000);
        model.addAttribute("me", account);
        model.addAttribute("admin", account.isAdmin());
        model.addAttribute("data", dashboard.dashboard(account, page));
        model.addAttribute("page", page);
        return "dashboard";
    }

    @GetMapping("/api/floor")
    @ResponseBody
    DashboardService.Floor map() {
        return dashboard.floor();
    }

    @PostMapping("/bookings")
    String reserve(Principal principal, @RequestParam long computerId, @RequestParam int minutes,
                   @RequestParam(required = false) LocalDateTime start,
                   @RequestParam(defaultValue = "") String email, RedirectAttributes flash) {
        var actor = viewer(principal);
        var customer = actor.isAdmin() ? accounts.findByEmail(Account.normalize(email))
                .orElseThrow(() -> new ClubException("Клиент с такой почтой не найден.")) : actor;
        bookings.reserve(customer, computerId, start, minutes);
        return success(flash, start == null ? "Игра началась." : "Бронь создана.");
    }

    @PostMapping("/bookings/{id}")
    String change(Principal principal, @PathVariable long id, @RequestParam BookingService.Action action,
                  RedirectAttributes flash) {
        bookings.change(viewer(principal), id, action);
        return success(flash, "Состояние брони обновлено.");
    }

    @PostMapping("/customer/top-ups")
    String request(Principal principal, @RequestParam int amount, RedirectAttributes flash) {
        wallet.request(viewer(principal), amount);
        return success(flash, "Заявка отправлена. Оплатите её на кассе клуба.");
    }

    @PostMapping("/admin/top-ups/{id}")
    String review(Principal principal, @PathVariable long id, @RequestParam boolean approve, RedirectAttributes flash) {
        wallet.review(viewer(principal), id, approve);
        return success(flash, approve ? "Деньги зачислены." : "Заявка отклонена.");
    }

    @PostMapping("/admin/computers")
    String save(@RequestParam(required = false) Long id, @RequestParam String code, @RequestParam long zoneId,
                @RequestParam String hardware, @RequestParam(defaultValue = "false") boolean maintenance,
                RedirectAttributes flash) {
        floor.save(id, code, zoneId, hardware, maintenance);
        return success(flash, "Компьютер сохранён.");
    }

    @PostMapping("/admin/zones/{id}")
    String rate(@PathVariable long id, @RequestParam int rate, RedirectAttributes flash) {
        floor.setRate(id, rate);
        return success(flash, "Тариф обновлён для новых броней.");
    }

    private String success(RedirectAttributes flash, String message) {
        flash.addFlashAttribute("success", message);
        return "redirect:/";
    }

    @ExceptionHandler(ClubException.class)
    String invalid(ClubException error, RedirectAttributes flash) {
        flash.addFlashAttribute("problem", error.getMessage());
        return "redirect:/";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    String conflict(RedirectAttributes flash) {
        flash.addFlashAttribute("problem", "Конфликт данных. Проверьте номер ПК, занятость или открытую заявку.");
        return "redirect:/";
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    String badInput(RedirectAttributes flash) {
        flash.addFlashAttribute("problem", "Проверьте значения полей.");
        return "redirect:/";
    }
}
