package de.wps.ddd.kino.nutzerverwaltung.infrastructure.web;

import org.springframework.security.core.Authentication;

import java.util.List;

public record UserSessionResponseDTO(String benutzername, List<String> authorities) {

    public static UserSessionResponseDTO aus(Authentication authentication) {
        return new UserSessionResponseDTO(
                authentication.getName(),
                authentication.getAuthorities().stream()
                        .map(authority -> authority.getAuthority())
                        .toList()
        );
    }
}
