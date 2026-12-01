
package com.weddingphotofinder.auth.event;

import com.weddingphotofinder.auth.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PhotographerEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public PhotographerEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishPhotographerActivated(
            UUID userId,
            String fullName,
            String email,
            String phone
    ) {

        PhotographerActivatedEvent event =
                new PhotographerActivatedEvent(
                        UUID.randomUUID(),
                        userId,
                        fullName,
                        email,
                        phone
                );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.PHOTOGRAPHER_ACTIVATED_ROUTING_KEY,
                event
        );
    }
}
