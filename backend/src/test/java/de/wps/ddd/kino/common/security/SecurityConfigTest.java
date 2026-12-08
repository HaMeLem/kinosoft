package de.wps.ddd.kino.common.security;

import de.wps.ddd.kino.einlasskontrolle.application.EinlasskontrolleService;
import de.wps.ddd.kino.einlasskontrolle.infrastructure.web.EinlassController;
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

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = EinlassController.class)
@Import({SecurityConfig.class, SecurityConfigTest.TestUsers.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EinlasskontrolleService einlasskontrolleService;

    @Test
    void protectedDomainWithoutCredentialsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/intern/einlass/not-mapped"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void matchingAuthoritiesCanAccessTheirProtectedDomains() throws Exception {
        mockMvc.perform(get("/api/intern/einlass/not-mapped")
                        .header(AUTHORIZATION, basic("sabine")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/intern/einlass/not-mapped")
                        .header(AUTHORIZATION, basic("ramesh")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/intern/filmvorfuehrung/not-mapped")
                        .header(AUTHORIZATION, basic("ramesh")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/intern/filmvorfuehrung/not-mapped")
                        .header(AUTHORIZATION, basic("manager")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/intern/einlass/not-mapped")
                        .header(AUTHORIZATION, basic("manager")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/intern/wochenplanung/not-mapped")
                        .header(AUTHORIZATION, basic("manager")))
                .andExpect(status().isNotFound());
    }

    @Test
    void differentAuthorityCannotAccessProtectedDomain() throws Exception {
        mockMvc.perform(get("/api/intern/filmvorfuehrung/not-mapped")
                        .header(AUTHORIZATION, basic("sabine")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/intern/wochenplanung/not-mapped")
                        .header(AUTHORIZATION, basic("ramesh")))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicDomainDoesNotRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/programm"))
                .andExpect(status().isNotFound());
    }

    private String basic(String username) {
        String credentials = username + ":pass";
        return "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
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
