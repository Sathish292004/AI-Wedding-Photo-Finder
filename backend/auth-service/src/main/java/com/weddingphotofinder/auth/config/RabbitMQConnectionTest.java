
package com.weddingphotofinder.auth.config;

import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConnectionTest {

    @Bean
    public ApplicationRunner testRabbitMQConnection(
            ConnectionFactory connectionFactory) {

        return args -> {
            try (var connection = connectionFactory.createConnection()) {
                System.out.println(
                        "SUCCESS: Connected to RabbitMQ: "
                                + connection.isOpen()
                );
            }
        };
    }
}
