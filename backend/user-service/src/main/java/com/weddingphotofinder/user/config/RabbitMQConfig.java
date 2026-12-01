
package com.weddingphotofinder.user.config;

import com.weddingphotofinder.user.event.PhotographerActivatedEvent;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.amqp.support.converter.DefaultClassMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    public static final String EXCHANGE = "wedding.events";

    public static final String PHOTOGRAPHER_ACTIVATED_QUEUE =
            "photographer.activated.queue";

    public static final String PHOTOGRAPHER_ACTIVATED_ROUTING_KEY =
            "photographer.activated";

    @Value("${spring.rabbitmq.host:localhost}")
    private String host;

    @Value("${spring.rabbitmq.port:5672}")
    private int port;

    @Value("${spring.rabbitmq.username}")
    private String username;

    @Value("${spring.rabbitmq.password}")
    private String password;

    @Value("${spring.rabbitmq.virtual-host:/}")
    private String virtualHost;


    // RabbitMQ connection
    @Bean
    public ConnectionFactory rabbitConnectionFactory() {

        CachingConnectionFactory connectionFactory =
                new CachingConnectionFactory(host, port);

        connectionFactory.setUsername(username);
        connectionFactory.setPassword(password);
        connectionFactory.setVirtualHost(virtualHost);

        return connectionFactory;
    }


    // JSON message converter
    @Bean
    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {

        JacksonJsonMessageConverter converter =
                new JacksonJsonMessageConverter();

        DefaultClassMapper classMapper = new DefaultClassMapper();

        // Trust only the event packages used by this application
        classMapper.setTrustedPackages(
                "com.weddingphotofinder.auth.event",
                "com.weddingphotofinder.user.event"
        );

        // Map Auth Service event class to User Service event class
        classMapper.setIdClassMapping(
                Map.of(
                        "com.weddingphotofinder.auth.event.PhotographerActivatedEvent",
                        PhotographerActivatedEvent.class,

                        "photographerActivated",
                        PhotographerActivatedEvent.class
                )
        );

        converter.setClassMapper(classMapper);

        return converter;
    }


    // RabbitTemplate
    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory rabbitConnectionFactory,
            JacksonJsonMessageConverter converter) {

        RabbitTemplate rabbitTemplate =
                new RabbitTemplate(rabbitConnectionFactory);

        rabbitTemplate.setMessageConverter(converter);

        return rabbitTemplate;
    }


    // RabbitAdmin
    @Bean
    public RabbitAdmin rabbitAdmin(
            ConnectionFactory rabbitConnectionFactory) {

        return new RabbitAdmin(rabbitConnectionFactory);
    }


    // Durable exchange
    @Bean
    public DirectExchange weddingExchange() {

        return new DirectExchange(EXCHANGE, true, false);
    }


    // Durable queue
    @Bean
    public Queue photographerActivatedQueue() {

        return QueueBuilder
                .durable(PHOTOGRAPHER_ACTIVATED_QUEUE)
                .build();
    }


    // Queue binding
    @Bean
    public Binding photographerActivatedBinding(
            Queue photographerActivatedQueue,
            DirectExchange weddingExchange) {

        return BindingBuilder
                .bind(photographerActivatedQueue)
                .to(weddingExchange)
                .with(PHOTOGRAPHER_ACTIVATED_ROUTING_KEY);
    }


    // RabbitMQ listener container factory
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory rabbitConnectionFactory,
            JacksonJsonMessageConverter converter) {

        SimpleRabbitListenerContainerFactory factory =
                new SimpleRabbitListenerContainerFactory();

        factory.setConnectionFactory(rabbitConnectionFactory);
        factory.setMessageConverter(converter);

        return factory;
    }
}
