package de.wps.ddd.kino.nutzerverwaltung.application;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnmeldungService {

    private final AuthenticationManager authenticationManager;

    // Spring Security prüft damit Benutzername und Passwort gegen den konfigurierten UserDetailsService.
    public Authentication anmelden(String benutzername, String passwort) {
        return authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(benutzername, passwort));
    }
}
