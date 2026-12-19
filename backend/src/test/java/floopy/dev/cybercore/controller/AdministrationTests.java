package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dao.ChatDao;
import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.repository.AccountRepository;
import floopy.dev.cybercore.repository.TopUpRepository;
import floopy.dev.cybercore.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AdministrationTests {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired WalletService wallet;
    @Autowired TopUpRepository topUps;
    @Autowired ChatDao chat;

    private Account desk, player;
    private RequestPostProcessor admin, customer;

    @BeforeEach
    void setup() {
        desk = accounts.save(new Account("desk@test.org", "Desk", "unused", Account.Role.ADMIN));
        player = accounts.save(new Account("player@test.org", "Player", "unused", Account.Role.CUSTOMER));
        admin = user(desk.getEmail()).roles("ADMIN");
        customer = user(player.getEmail()).roles("CUSTOMER");
    }

    @Test
    void onlyAdminManagesPlayersAndCannotRemoveStaff() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users").with(customer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users").with(customer).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/" + player.getId()).with(customer).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/" + player.getId()).with(admin)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/" + desk.getId()).with(admin).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/admin/users").with(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(player.getEmail()))
                .andExpect(jsonPath("$[*].passwordHash").doesNotExist());
    }

    @Test
    void deletionClearsChatAndRevokesSessionEvenAfterEmailReuse() throws Exception {
        String registration = """
                {"email":"new@test.org","name":"New","password":"test-player","role":"ADMIN"}
                """;
        mvc.perform(post("/api/admin/users").with(admin).with(csrf()).contentType("application/json")
                .content(registration)).andExpect(status().isCreated());
        var created = accounts.findByEmail("new@test.org").orElseThrow();
        assertThat(created.isAdmin()).isFalse();
        var login = mvc.perform(post("/api/login").with(csrf()).param("username", created.getEmail())
                .param("password", "test-player")).andExpect(status().isNoContent()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession();
        chat.send(created.getId(), desk.getId(), "Test");
        mvc.perform(delete("/api/admin/users/" + created.getId()).with(admin).with(csrf()))
                .andExpect(status().isNoContent());
        accounts.flush();
        assertThat(chat.history(created.getId(), Long.MAX_VALUE, 10)).isEmpty();
        assertThat(accounts.findByEmail("new@test.org")).isEmpty();
        mvc.perform(get("/api/admin/users").with(admin)).andExpect(jsonPath("$[?(@.id == " +
                created.getId() + ")]").isEmpty());
        mvc.perform(post("/api/register").with(csrf()).contentType("application/json").content(registration))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/customer/chat").session(session)).andExpect(status().isUnauthorized());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void pendingAndCreditedPaymentsPreventDeletion() throws Exception {
        wallet.request(player, 100);
        String path = "/api/admin/users/" + player.getId();
        mvc.perform(delete(path).with(admin).with(csrf())).andExpect(status().isConflict());
        wallet.review(desk, topUps.findTop20ByCustomerIdOrderByRequestedAtDesc(player.getId()).getFirst().getId(), true);
        mvc.perform(delete(path).with(admin).with(csrf())).andExpect(status().isConflict());
    }

    @Test
    void privateMessagesAreScopedAndReadReceiptsAreDirectional() throws Exception {
        var other = accounts.save(new Account("other@test.org", "Other", "unused", Account.Role.CUSTOMER));
        String thread = "/api/admin/chat/" + player.getId();
        mvc.perform(get(thread).with(customer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/chat/" + desk.getId()).with(admin)).andExpect(status().isConflict());
        mvc.perform(post("/api/customer/chat").with(customer).with(csrf()).contentType("application/json")
                .content("{\"body\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/customer/chat").with(customer).with(csrf()).contentType("application/json")
                .content("{\"body\":\" Вопрос \",\"admin\":true,\"target\":" + other.getId() + "}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/customer/chat").with(user(other.getEmail()).roles("CUSTOMER")))
                .andExpect(jsonPath("$.messages").isEmpty());
        mvc.perform(get("/api/admin/chat").with(admin)).andExpect(jsonPath("$[0].unread").value(1))
                .andExpect(jsonPath("$[0].snippet").value("Вопрос"));
        mvc.perform(get(thread).with(admin)).andExpect(jsonPath("$.messages[0].admin").value(false));
        long first = chat.history(player.getId(), Long.MAX_VALUE, 1).getFirst().id();
        mvc.perform(post(thread).with(admin).with(csrf()).contentType("application/json")
                .content("{\"body\":\"Ответ\"}")).andExpect(status().isCreated());
        mvc.perform(post(thread + "/read").with(admin).with(csrf()).contentType("application/json")
                .content("{\"through\":" + first + "}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/customer/chat").with(customer))
                .andExpect(jsonPath("$.messages[0].seen").value(true))
                .andExpect(jsonPath("$.messages[1].seen").value(false))
                .andExpect(jsonPath("$.messages[1].body").value("Ответ"));
        assertThat(chat.unread(player.getId(), false)).isOne();
        assertThat(chat.unread(desk.getId(), true)).isZero();
    }

    @Test
    void olderMessagesUseExclusiveCursor() throws Exception {
        for (int i = 0; i < 51; i++) chat.send(player.getId(), desk.getId(), "item " + i);
        mvc.perform(get("/api/customer/chat").with(customer)).andExpect(jsonPath("$.more").value(true))
                .andExpect(jsonPath("$.messages[0].body").value("item 1"));
        long before = chat.history(player.getId(), Long.MAX_VALUE, 50).getLast().id();
        mvc.perform(get("/api/customer/chat").param("before", Long.toString(before)).with(customer))
                .andExpect(jsonPath("$.more").value(false)).andExpect(jsonPath("$.messages[0].body").value("item 0"));
    }
}
