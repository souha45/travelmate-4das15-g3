package com.travelmate.notification_service.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "destination.events";
    public static final String QUEUE_REVIEW_POSTED = "notification.review-posted";

    @Bean
    public TopicExchange destinationEvents() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue reviewPostedQueue() {
        return QueueBuilder.durable(QUEUE_REVIEW_POSTED).build();
    }

    @Bean
    public Binding reviewPostedBinding() {
        return BindingBuilder.bind(reviewPostedQueue()).to(destinationEvents()).with("review.posted");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        DefaultJacksonJavaTypeMapper typeMapper = new DefaultJacksonJavaTypeMapper();
        typeMapper.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
