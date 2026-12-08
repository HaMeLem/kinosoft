package de.wps.ddd.kino.common.security;

import com.jayway.jsonpath.JsonPath;
import de.wps.ddd.kino.einlasskontrolle.application.EinlasskontrolleService;
import de.wps.ddd.kino.einlasskontrolle.infrastructure.web.EinlassController;
import de.wps.ddd.kino.nutzerverwaltung.application.AnmeldungService;
import de.wps.ddd.kino.nutzerverwaltung.infrastructure.web.AnmeldungController;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EinlassController.class, AnmeldungController.class})
@Import({SecurityConfig.class, AnmeldungService.class, SecurityConfigTest.TestUsers.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EinlasskontrolleService einlasskontrolleService;

    @Test
    void protectedDomainWithoutSessionRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/intern/einlass/not-mapped"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginCreatesSessionAndAllowsMatchingAuthority() throws Exception {
        Csrf csrf = csrf();
        MvcResult login = login("sabine", csrf);
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/api/intern/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.benutzername").value("sabine"))
                .andExpect(jsonPath("$.authorities[0]").value("EINLASSKONTROLLE"));
        mockMvc.perform(get("/api/intern/einlass/not-mapped").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginRejectsInvalidCredentials() throws Exception {
        Csrf csrf = csrf();

        mockMvc.perform(post("/api/intern/auth/login")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"benutzername":"sabine","passwort":"falsch"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sessionCannotAccessDomainWithoutMatchingAuthority() throws Exception {
        MockHttpSession session = (MockHttpSession) login("sabine", csrf())
                .getRequest().getSession(false);

        mockMvc.perform(get("/api/intern/filmvorfuehrung/not-mapped").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicDomainDoesNotRequireSession() throws Exception {
        mockMvc.perform(get("/api/programm"))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicWriteEndpointDoesNotRequireCsrfToken() throws Exception {
        mockMvc.perform(post("/api/kartenverkauf/not-mapped"))
                .andExpect(status().isNotFound());
    }

    @Test
    void logoutInvalidatesSession() throws Exception {
        Csrf csrf = csrf();
        MockHttpSession session = (MockHttpSession) login("manager", csrf)
                .getRequest().getSession(false);

        mockMvc.perform(post("/api/intern/auth/logout")
                        .session(session)
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/intern/auth/session").session(session))
                .andExpect(status().isUnauthorized());
    }

    private MvcResult login(String username, Csrf csrf) throws Exception {
        return mockMvc.perform(post("/api/intern/auth/login")
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"benutzername":"%s","passwort":"pass"}
                                """.formatted(username)))
                .andExpect(status().isOk())
                .andReturn();
    }

    private Csrf csrf() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/intern/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        return new Csrf(JsonPath.read(result.getResponse().getContentAsString(), "$.token"), cookie);
    }

    private record Csrf(String token, Cookie cookie) {
    }

    @TestConfiguration
    @EnableWebSecurity
    static class TestUsers {

        @Bean
        InMemoryUserDetailsManager userDetailsService() {
            return new InMemoryUserDetailsManager(
                    User.withUsername("manager").password("{noop}pass")
                            .authorities("EINLASSKONTROLLE", "FILMVORFUEHRUNG", "WOCHENPLANUNG").build(),
                    User.withUsername("sabine").password("{noop}pass")
                            .authorities("EINLASSKONTROLLE").build(),
                    User.withUsername("ramesh").password("{noop}pass")
                            .authorities("FILMVORFUEHRUNG", "EINLASSKONTROLLE").build()
            );
        }
    }
}
