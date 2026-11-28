package tn.esprit.apigatew.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

// Random UNIQUEMENT pour le service "candidat" ; "job" garde Round Robin
@Configuration
@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
public class LoadBalancerConfiguration {
}