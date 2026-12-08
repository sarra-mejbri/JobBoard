package tn.esprit.apigatew.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * Atelier Keycloak : la Gateway valide le JWT puis applique des regles par role.
 * GET /candidat/**  : user ou admin
 * POST/PUT/DELETE /candidat/** : admin seulement
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String CLIENT_ID = "apiGateway";

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity serverHttpSecurity) {
        return serverHttpSecurity
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**").permitAll()
                        // L'ordre compte : la regle GET est testee avant la regle generale
                        .pathMatchers(HttpMethod.GET, "/candidat/**").hasAnyRole("user", "admin")
                        .pathMatchers("/candidat/**").hasRole("admin")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtConverter())))
                .build();
    }

    /**
     * Spring ne lit pas resource_access tout seul : ce convertisseur transforme
     * resource_access.apiGateway.roles du token en autorites ROLE_admin / ROLE_user.
     */
    @Bean
    @SuppressWarnings("unchecked")
    public ReactiveJwtAuthenticationConverter jwtConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess == null || resourceAccess.get(CLIENT_ID) == null) {
                return Flux.empty();
            }
            Map<String, List<String>> client = (Map<String, List<String>>) resourceAccess.get(CLIENT_ID);
            List<String> roles = client.get("roles");
            if (roles == null) {
                return Flux.empty();
            }
            return Flux.fromIterable(roles)
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }
}