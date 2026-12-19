package de.wps.ddd.kino.common.security;

import de.wps.ddd.kino.nutzerverwaltung.Berechtigung;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {

    // Gemeinsame HTTP-Sicherheitsregeln; die fachlichen Berechtigungen werden hier auf API-Bereiche abgebildet.
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        // Diese Endpunkte bleiben für den öffentlichen, anonymen Kaufablauf nutzbar.
                        .ignoringRequestMatchers("/api/kartenverkauf/**", "/api/zahlung/**"))
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository))
                .sessionManagement(Customizer.withDefaults())
                // Die interne Anwendung authentifiziert sich einmalig per Login und danach über das Session-Cookie.
                .httpBasic(AbstractHttpConfigurer::disable)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/intern/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/intern/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/intern/auth/session").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/intern/auth/logout").authenticated()
                        // Backend-Prüfungen sind die verbindliche Zugriffskontrolle, unabhängig von der Frontend-Anzeige.
                        .requestMatchers("/api/intern/einlass/**")
                        .hasAuthority(Berechtigung.EINLASSKONTROLLE.name())
                        .requestMatchers("/api/intern/filmvorfuehrung/**")
                        .hasAuthority(Berechtigung.FILMVORFUEHRUNG.name())
                        .requestMatchers("/api/intern/wochenplanung/**")
                        .hasAuthority(Berechtigung.WOCHENPLANUNG.name())
                        // Alle übrigen APIs gehören zur öffentlichen Webseite und bleiben anonym erreichbar.
                        .anyRequest().permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/api/intern/auth/logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "XSRF-TOKEN")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler()));

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        // Der Browser kann den CSRF-Token auslesen und als Header mitsenden;
        // das Authentifizierungs-Cookie selbst bleibt davon unabhängig geschützt.
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        return repository;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://localhost:8081",
                "http://frontend:8081"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "X-Requested-With", "X-XSRF-TOKEN"));
        // Für Session-Authentifizierung müssen Browser Cookies bei Cross-Origin-Requests mitsenden dürfen.
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}