package com.awd.candidat.health;

import com.awd.candidat.repository.AddressRepository;
import com.awd.candidat.repository.CandidateRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * HealthIndicator personnalisé : apparaît dans /actuator/health sous le nom "candidat"
 * (nom du bean sans le suffixe HealthIndicator).
 * Il vérifie que les données métier sont accessibles et publie quelques chiffres.
 * S'il passe DOWN, le statut global passe DOWN et, grâce à eureka.client.healthcheck.enabled,
 * l'instance passe DOWN dans le dashboard Eureka.
 */
@Component
public class CandidatHealthIndicator implements HealthIndicator {

    private final CandidateRepository candidateRepository;
    private final AddressRepository addressRepository;

    public CandidatHealthIndicator(CandidateRepository candidateRepository,
                                   AddressRepository addressRepository) {
        this.candidateRepository = candidateRepository;
        this.addressRepository = addressRepository;
    }

    @Override
    public Health health() {
        try {
            long candidates = candidateRepository.count();
            long addresses = addressRepository.count();
            return Health.up()
                    .withDetail("candidates", candidates)
                    .withDetail("addresses", addresses)
                    .build();
        } catch (Exception e) {
            return Health.down(e)
                    .withDetail("reason", "Impossible de lire les candidats")
                    .build();
        }
    }
}
