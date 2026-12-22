package com.travelmate.notification_service.config;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMQConfig {
    public static final String TRANSPORT_QUEUE = "transportQueue";
    public static final String EXCHANGE = "travelmate.events";
    public static final String QUEUE_NOTIFICATIONS = "notification.queue";
    public static final String USER_QUEUE = "userQueue";

    public static final String DESTINATION_EXCHANGE = "destination.events";
    public static final String QUEUE_REVIEW_POSTED = "notification.review-posted";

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
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        DefaultJacksonJavaTypeMapper typeMapper = new DefaultJacksonJavaTypeMapper();
        typeMapper.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
    @Bean

    public ConnectionFactory connectionFactory() {
        CachingConnectionFactory factory = new CachingConnectionFactory("localhost", 5672);
        factory.setUsername("guest");
        factory.setPassword("guest");
        return factory;
    }
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        return factory;
    }
    @Bean
    public Queue transportQueue() {
        return new Queue(TRANSPORT_QUEUE, true);
    }
    @Bean
    public Queue userQueue() {
        return new Queue(USER_QUEUE, true);
    }

    @Bean
    TopicExchange destinationEvents() {
        return new TopicExchange(DESTINATION_EXCHANGE, true, false);
    }

    @Bean
    Queue reviewPostedQueue() {
        return QueueBuilder.durable(QUEUE_REVIEW_POSTED).build();
    }

    @Bean
    Binding reviewPostedBinding(Queue reviewPostedQueue, TopicExchange destinationEvents) {
        return BindingBuilder.bind(reviewPostedQueue)
                .to(destinationEvents)
                .with("review.posted");
    }

}