package floopy.dev.cybercore.service;

import floopy.dev.cybercore.dao.AccountView;
import floopy.dev.cybercore.dao.ChatDao;
import floopy.dev.cybercore.exception.ClubException;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.repository.AccountRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static floopy.dev.cybercore.exception.ClubException.require;

@Service
@Transactional(readOnly = true)
public class ChatService {
    private static final int PAGE = 50;
    private final ChatDao chat;
    private final AccountRepository accounts;

    public ChatService(ChatDao chat, AccountRepository accounts) {
        this.chat = chat;
        this.accounts = accounts;
    }

    public record Conversation(AccountView customer, List<ChatDao.Message> messages, boolean more) {}

    public List<ChatDao.ThreadPreview> inbox() {
        return chat.inbox();
    }

    private Account customer(Account actor, Long target, boolean lock) {
        require(actor.isAdmin() == (target != null), "Диалог недоступен.");
        long id = actor.isAdmin() ? target : actor.getId();
        return (lock ? accounts.lockById(id) : accounts.findByIdAndDeletedAtIsNull(id))
                .filter(a -> !a.isAdmin()).orElseThrow(ClubException::missing);
    }

    public Conversation history(Account actor, Long target, Long before) {
        var customer = customer(actor, target, false);
        var items = chat.history(customer.getId(), before == null ? Long.MAX_VALUE : before, PAGE + 1);
        return new Conversation(AccountView.of(customer),
                items.subList(0, Math.min(PAGE, items.size())).reversed(), items.size() > PAGE);
    }

    @Transactional
    public void send(Account actor, Long target, String body) {
        var customer = customer(actor, target, true);
        chat.send(customer.getId(), actor.getId(), body.strip());
    }

    @Transactional
    public void read(Account actor, Long target, long through) {
        var customer = customer(actor, target, false);
        chat.markRead(customer.getId(), actor.isAdmin(), through);
    }
}
