package de.wps.ddd.kino.nutzerverwaltung.infrastructure.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import static org.assertj.core.api.Assertions.assertThat;

class DemoBenutzerRunnerTest {

    private final InMemoryUserDetailsManager benutzerManager = new InMemoryUserDetailsManager();
    private final CommandLineRunner runner =
            new DemoBenutzerKonfiguration().demoBenutzerRunner(benutzerManager);

    @Test
    void run_registriertDemoBenutzerMitDenVorgesehenenBerechtigungen() throws Exception {
        runner.run();

        assertBenutzerHatBerechtigungen("manager", "EINLASSKONTROLLE", "FILMVORFUEHRUNG", "WOCHENPLANUNG");
        assertBenutzerHatBerechtigungen("sabine", "EINLASSKONTROLLE");
        assertBenutzerHatBerechtigungen("ramesh", "FILMVORFUEHRUNG", "EINLASSKONTROLLE");
    }

    @Test
    void run_verwendetUnverschluesseltesDemoPasswort() throws Exception {
        runner.run();

        UserDetails manager = benutzerManager.loadUserByUsername("manager");
        assertThat(manager.getPassword()).isEqualTo("{noop}pass");
    }

    private void assertBenutzerHatBerechtigungen(String benutzername, String... berechtigungen) {
        assertThat(benutzerManager.loadUserByUsername(benutzername).getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder(berechtigungen);
    }
}
