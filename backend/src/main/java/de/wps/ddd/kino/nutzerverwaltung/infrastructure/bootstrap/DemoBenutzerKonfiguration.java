package de.wps.ddd.kino.nutzerverwaltung.infrastructure.bootstrap;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.util.List;

@Configuration
@Profile("demo")
class DemoBenutzerKonfiguration {

    @Bean
    InMemoryUserDetailsManager demoBenutzerManager() {
        return new InMemoryUserDetailsManager();
    }

    @Bean
    CommandLineRunner demoBenutzerRunner(InMemoryUserDetailsManager benutzerManager) {
        return args -> {
            List<UserDetails> demoBenutzer = List.of(
                    benutzer("manager", "EINLASSKONTROLLE", "FILMVORFUEHRUNG", "WOCHENPLANUNG"),
                    benutzer("sabine", "EINLASSKONTROLLE"),
                    benutzer("ramesh", "FILMVORFUEHRUNG", "EINLASSKONTROLLE")
            );

            demoBenutzer.forEach(benutzerManager::createUser);
        };
    }

    private UserDetails benutzer(String benutzername, String... berechtigungen) {
        return User.withUsername(benutzername)
                .password("{noop}pass")
                .authorities(berechtigungen)
                .build();
    }
}
