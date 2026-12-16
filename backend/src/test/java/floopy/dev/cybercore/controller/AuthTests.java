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
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"name\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
        mvc.perform(post("/register").with(csrf()).param("email", "Test@example.org")
                        .param("name", "Test").param("password", "playtime123").param("role", "ADMIN"))
                .andExpect(redirectedUrl("/login?registered"));
        Account account = accounts.findByEmail("test@example.org").orElseThrow();
        assertThat(account.isAdmin()).isFalse();
        assertThat(account.getPasswordHash()).isNotEqualTo("playtime123");
        mvc.perform(post("/login").with(csrf()).param("username", account.getEmail()).param("password", "playtime123"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void endpointsRequireCsrfAndCorrectRole() throws Exception {
        mvc.perform(post("/register")).andExpect(status().isForbidden());
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/computers").with(user("player").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void rendersBothDashboardsAndPublicStationDetails() throws Exception {
        for (var role : Account.Role.values()) {
            var account = accounts.save(new Account(role + "@test.org", "User", "unused", role));
            var login = user(account.getEmail()).roles(role.name());
            mvc.perform(get("/").with(login)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(
                            account.isAdmin() ? "Касса" : "Кошелёк")));
            mvc.perform(get("/api/floor").with(login)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.stations[0].code").value("PC-01"))
                    .andExpect(jsonPath("$.stations[0].rate").value(600));
        }
    }
}
