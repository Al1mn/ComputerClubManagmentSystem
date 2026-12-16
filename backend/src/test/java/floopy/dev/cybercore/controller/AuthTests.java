package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.model.Account;
import floopy.dev.cybercore.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AuthTests {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;

    @Test
    void registrationAlwaysCreatesCustomerAndAllowsLogin() throws Exception {
        mvc.perform(get("/api/session")).andExpect(status().isOk())
                .andExpect(jsonPath("$.csrfToken").isNotEmpty())
                .andExpect(jsonPath("$.user").isEmpty());
        mvc.perform(post("/api/register").with(csrf()).contentType("application/json").content("""
                {"email":"Test@example.org","name":"Test","password":"playtime123","role":"ADMIN"}
                """)).andExpect(status().isCreated());
        Account account = accounts.findByEmail("test@example.org").orElseThrow();
        assertThat(account.isAdmin()).isFalse();
        assertThat(account.getPasswordHash()).isNotEqualTo("playtime123");
        var result = mvc.perform(post("/api/login").with(csrf())
                        .param("username", account.getEmail()).param("password", "playtime123"))
                .andExpect(status().isNoContent()).andReturn();
        var session = (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession();
        mvc.perform(get("/api/session").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value(account.getEmail()))
                .andExpect(jsonPath("$.user.admin").value(false))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
        mvc.perform(post("/api/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void endpointsRequireCsrfAndCorrectRole() throws Exception {
        mvc.perform(post("/api/register")).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/floor")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/computers").with(user("player").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/customer/top-ups").with(user("desk").roles("ADMIN")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void returnsBothDashboardsAndStationDetails() throws Exception {
        for (var role : Account.Role.values()) {
            var account = accounts.save(new Account(role + "@test.org", "User", "unused", role));
            var login = user(account.getEmail()).roles(role.name());
            mvc.perform(get("/api/dashboard").with(login)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.zones[0].name").value("Standard"))
                    .andExpect(account.isAdmin() ? jsonPath("$.balance").isEmpty() : jsonPath("$.balance.total").value(0));
            mvc.perform(get("/api/floor").with(login)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.stations[0].code").value("PC-01"))
                    .andExpect(jsonPath("$.stations[0].rate").value(600));
        }
    }

    @Test
    void invalidBodiesReturnJsonErrors() throws Exception {
        mvc.perform(post("/api/register").with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(post("/api/admin/top-ups/12").with(user("staff").roles("ADMIN"))
                        .with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }
}
