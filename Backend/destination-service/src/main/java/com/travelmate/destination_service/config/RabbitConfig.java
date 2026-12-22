package com.travelmate.destination_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "destination.events";
    public static final String QUEUE_USER_DELETED = "destination.user-deleted";
    public static final String RK_REVIEW_POSTED = "review.posted";
    public static final String RK_USER_DELETED = "user.deleted";

    @Bean
    public TopicExchange destinationEvents() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Queue de destination : reçoit UserDeleted (durable, comme dans le workshop). */
    @Bean
    public Queue userDeletedQueue() {
        return QueueBuilder.durable(QUEUE_USER_DELETED).build();
    }

    @Bean
    public Binding userDeletedBinding() {
        return BindingBuilder.bind(userDeletedQueue()).to(destinationEvents()).with(RK_USER_DELETED);
    }

    /** JSON, avec le type déduit du paramètre du @RabbitListener (et non du nom de classe de l'émetteur). */
    @Bean
    public MessageConverter jsonMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        DefaultJacksonJavaTypeMapper typeMapper = new DefaultJacksonJavaTypeMapper();
        typeMapper.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}