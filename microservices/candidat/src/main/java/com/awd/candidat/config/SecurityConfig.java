package com.awd.candidat.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Atelier Keycloak MS : Candidat refait sa propre verification du token.
 * 1er niveau : toute requete doit porter un JWT valide (sauf Swagger, H2, actuator).
 * 2e niveau : @PreAuthorize sur les methodes du controller (voir MethodSecurityConfig).
 *
 * Atelier Docker : avec le profil "docker" (app.security.enabled=false), Keycloak n'est pas
 * joignable depuis le conteneur, la securite est donc desactivee pour tester l'image seule.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String CLIENT_ID = "apiGateway";

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin()));   // console H2

        if (!securityEnabled) {
            // Profil docker : toutes les requetes sont autorisees
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2/**", "/actuator/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /**
     * Lit resource_access.apiGateway.roles dans le token (meme token que celui
     * qui traverse la Gateway) et cree les autorites ROLE_admin / ROLE_user.
     */
    @Bean
    @SuppressWarnings("unchecked")
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess == null || resourceAccess.get(CLIENT_ID) == null) {
                return List.of();
            }
            Map<String, Collection<String>> client = (Map<String, Collection<String>>) resourceAccess.get(CLIENT_ID);
            Collection<String> roles = client.get("roles");
            if (roles == null) {
                return List.of();
            }
            return roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return converter;
    }
}