package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dao.ChatDao;
import floopy.dev.cybercore.service.AccountService;
import floopy.dev.cybercore.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ChatController {
    private final ChatService chat;
    private final AccountService accounts;

    public ChatController(ChatService chat, AccountService accounts) {
        this.chat = chat;
        this.accounts = accounts;
    }

    public record Send(@NotBlank @Size(max = 2000) String body) {}
    public record Read(@Positive long through) {}

    @GetMapping("/admin/chat")
    public List<ChatDao.ThreadPreview> inbox() {
        return chat.inbox();
    }

    @GetMapping({"/customer/chat", "/admin/chat/{target}"})
    public ChatService.Conversation history(Principal principal, @PathVariable(required = false) Long target,
                                            @RequestParam(required = false) Long before) {
        return chat.history(accounts.current(principal), target, before);
    }

    @PostMapping({"/customer/chat", "/admin/chat/{target}"})
    @ResponseStatus(HttpStatus.CREATED)
    public void send(Principal principal, @PathVariable(required = false) Long target, @Valid @RequestBody Send input) {
        chat.send(accounts.current(principal), target, input.body());
    }

    @PostMapping({"/customer/chat/read", "/admin/chat/{target}/read"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(Principal principal, @PathVariable(required = false) Long target, @Valid @RequestBody Read input) {
        chat.read(accounts.current(principal), target, input.through());
    }
}
