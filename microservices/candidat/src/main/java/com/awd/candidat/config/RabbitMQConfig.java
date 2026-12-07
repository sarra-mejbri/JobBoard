package com.awd.candidat.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Atelier RabbitMQ : declaration de la queue ecoutee par Candidat (consumer). */
@Configuration
public class RabbitMQConfig {

    public static final String JOB_QUEUE = "jobQueue";

    /** Queue durable : sa definition survit au redemarrage du broker. */
    @Bean
    public Queue jobQueue() {
        return new Queue(JOB_QUEUE, true);
    }
}
