package de.wps.ddd.kino.nutzerverwaltung.infrastructure.web;

import de.wps.ddd.kino.nutzerverwaltung.application.AnmeldungService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/intern/auth")
@RequiredArgsConstructor
public class AnmeldungController {

    private final AnmeldungService anmeldungService;
    private final SecurityContextRepository securityContextRepository;

    // Der Token wird als Cookie ausgegeben und vom Frontend für zustandsändernde Requests zurückgesendet.
    @GetMapping("/csrf")
    public CsrfTokenResponseDTO csrfToken(CsrfToken csrfToken) {
        return new CsrfTokenResponseDTO(csrfToken.getToken());
    }

    @PostMapping("/login")
    public UserSessionResponseDTO anmelden(
            @RequestBody AnmeldungRequestDTO request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        Authentication authentication;
        try {
            authentication = anmeldungService.anmelden(request.benutzername(), request.passwort());
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Anmeldung fehlgeschlagen");
        }

        // Der eigene Login-Endpunkt muss den SecurityContext explizit speichern,
        // damit Spring Security die Anmeldung auch bei nachfolgenden Requests erkennt.
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, servletResponse);

        return UserSessionResponseDTO.aus(authentication);
    }

    // Wird beim Laden der Anwendung verwendet, um den Zustand einer bestehenden Session wiederherzustellen.
    @GetMapping("/session")
    public UserSessionResponseDTO session(Authentication authentication) {
        return UserSessionResponseDTO.aus(authentication);
    }
}
