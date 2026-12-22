package com.travelmate.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "travelmate.events";
    public static final String QUEUE_NOTIFICATIONS = "notification.queue";

    /** Le bureau de tri : durable, il survit au redémarrage de RabbitMQ. */
    @Bean
    TopicExchange travelmateExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** La boîte aux lettres de notification-service. */
    @Bean
    Queue notificationQueue() {
        return QueueBuilder.durable(QUEUE_NOTIFICATIONS).build();
    }

    /** La règle : toutes les étiquettes (#) du bureau de tri vont dans cette boîte. */
    @Bean
    Binding notificationBinding(Queue notificationQueue, TopicExchange travelmateExchange) {
        return BindingBuilder.bind(notificationQueue).to(travelmateExchange).with("#");
    }

    /** Sans ce bean, Spring AMQP ne sait envoyer que du texte : il convertit nos objets en JSON. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}