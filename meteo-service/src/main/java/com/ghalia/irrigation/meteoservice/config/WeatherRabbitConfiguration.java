package com.ghalia.irrigation.meteoservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WeatherRabbitConfiguration {
    public static final String EXCHANGE_NAME = "irrigation.weather.events";
    public static final String ROUTING_KEY = "weather.conditions.changed.v1";

    @Bean
    TopicExchange weatherConditionsExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
