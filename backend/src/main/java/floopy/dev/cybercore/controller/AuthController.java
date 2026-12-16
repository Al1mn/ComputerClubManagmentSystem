package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dto.Registration;
import floopy.dev.cybercore.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {
    private final AccountService accounts;

    public AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping({"/login", "/register"})
    String auth(jakarta.servlet.http.HttpServletRequest request, Model model) {
        model.addAttribute("signup", "/register".equals(request.getRequestURI()));
        return "auth";
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute Registration input, BindingResult result, Model model) {
        model.addAttribute("signup", true);
        if (result.hasErrors()) {
            model.addAttribute("problem", "Проверьте имя, почту и пароль (от 8 символов до 72 байт).");
            return "auth";
        }
        try {
            accounts.register(input);
            return "redirect:/login?registered";
        } catch (DataIntegrityViolationException duplicate) {
            model.addAttribute("problem", "Не удалось создать аккаунт. Проверьте адрес или войдите.");
            return "auth";
        }
    }
}
