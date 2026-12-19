package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dao.DashboardResponse;
import floopy.dev.cybercore.dao.FloorResponse;
import floopy.dev.cybercore.service.AccountService;
import floopy.dev.cybercore.service.DashboardService;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final AccountService accounts;
    private final DashboardService dashboard;

    public DashboardController(AccountService accounts, DashboardService dashboard) {
        this.accounts = accounts;
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(Principal principal, @RequestParam(defaultValue = "0") int page) {
        return dashboard.dashboard(accounts.find(principal.getName()), Math.clamp(page, 0, 100000));
    }

    @GetMapping("/floor")
    public FloorResponse floor() {
        return dashboard.floor();
    }
}
