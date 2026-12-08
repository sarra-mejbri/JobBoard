package tn.esprit.apigatew;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewApplication.class, args);
    }

    /**
     * Routes de la Gateway (methode 1 : RouteLocator en Java).
     * lb://<nom> : le service est retrouve dans Eureka (load balancing).
     */
    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Candidat a le context-path /candidat : on garde le prefixe (pas de stripPrefix)
                // ex. /candidat/api/candidates -> candidat:8081/candidat/api/candidates
                .route("Candidat", r -> r.path("/candidat/**")
                        .uri("lb://candidat"))
                // Job n'a pas de context-path : /jobs/api/jobs -> job:8082/api/jobs
                .route("Job", r -> r.path("/jobs/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://job"))
                .build();
    }
}