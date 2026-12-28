package com.ghalia.irrigation.arrosageservice.config;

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
public class WeatherRabbitConfiguration {
    public static final String EXCHANGE_NAME = "irrigation.weather.events";
    public static final String ROUTING_KEY = "weather.conditions.changed.v1";
    public static final String QUEUE_NAME = "arrosage.weather.conditions.v1";
    public static final String DEAD_LETTER_EXCHANGE_NAME = "irrigation.weather.dlx";
    public static final String DEAD_LETTER_QUEUE_NAME = "arrosage.weather.conditions.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "weather.conditions.failed.v1";

    @Bean
    TopicExchange weatherConditionsExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    TopicExchange weatherDeadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE_NAME, true, false);
    }

    @Bean
    Queue weatherConditionsQueue() {
        return QueueBuilder.durable(QUEUE_NAME)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE_NAME)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    Queue weatherConditionsDeadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE_NAME).build();
    }

    @Bean
    Binding weatherConditionsBinding(Queue weatherConditionsQueue, TopicExchange weatherConditionsExchange) {
        return BindingBuilder.bind(weatherConditionsQueue)
                .to(weatherConditionsExchange)
                .with(ROUTING_KEY);
    }

    @Bean
    Binding weatherConditionsDeadLetterBinding(
            Queue weatherConditionsDeadLetterQueue,
            TopicExchange weatherDeadLetterExchange) {
        return BindingBuilder.bind(weatherConditionsDeadLetterQueue)
                .to(weatherDeadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
