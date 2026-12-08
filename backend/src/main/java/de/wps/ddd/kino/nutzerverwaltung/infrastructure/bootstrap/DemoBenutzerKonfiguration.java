package de.wps.ddd.kino.nutzerverwaltung.infrastructure.bootstrap;

import de.wps.ddd.kino.nutzerverwaltung.Berechtigung;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.util.Arrays;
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
                    benutzer("manager", Berechtigung.EINLASSKONTROLLE,
                            Berechtigung.FILMVORFUEHRUNG, Berechtigung.WOCHENPLANUNG),
                    benutzer("sabine", Berechtigung.EINLASSKONTROLLE),
                    benutzer("ramesh", Berechtigung.FILMVORFUEHRUNG, Berechtigung.EINLASSKONTROLLE)
            );

            demoBenutzer.forEach(benutzerManager::createUser);
        };
    }

    private UserDetails benutzer(String benutzername, Berechtigung... berechtigungen) {
        return User.withUsername(benutzername)
                .password("{noop}pass")
                .authorities(Arrays.stream(berechtigungen)
                        .map(Enum::name)
                        .toArray(String[]::new))
                .build();
    }
}
