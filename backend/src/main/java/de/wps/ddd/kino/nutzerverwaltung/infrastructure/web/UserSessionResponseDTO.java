package de.wps.ddd.kino.nutzerverwaltung.infrastructure.web;

import de.wps.ddd.kino.nutzerverwaltung.Berechtigung;
import org.springframework.security.core.Authentication;

import java.util.Arrays;
import java.util.List;

public record UserSessionResponseDTO(String benutzername, List<String> authorities) {

    public static UserSessionResponseDTO aus(Authentication authentication) {
        return new UserSessionResponseDTO(
                authentication.getName(),
                authentication.getAuthorities().stream()
                        .map(authority -> authority.getAuthority())
                        // Nur fachliche App-Rechte an das Frontend geben, keine Spring-internen Authorities.
                        .filter(authority -> Arrays.stream(Berechtigung.values())
                                .anyMatch(berechtigung -> berechtigung.name().equals(authority)))
                        .toList()
        );
    }
}
