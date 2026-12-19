package com.awd.candidat.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Atelier Keycloak MS : active les @PreAuthorize du controller.
 * Desactive avec le profil "docker" (app.security.enabled=false), sinon les @PreAuthorize
 * refuseraient toutes les requetes anonymes du conteneur.
 */
@Configuration
@EnableMethodSecurity
@ConditionalOnProperty(name = "app.security.enabled", havingValue = "true", matchIfMissing = true)
public class MethodSecurityConfig {
}
