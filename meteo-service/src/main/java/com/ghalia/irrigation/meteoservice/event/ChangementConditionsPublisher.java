package com.ghalia.irrigation.meteoservice.event;

import com.ghalia.irrigation.meteoservice.config.WeatherRabbitConfiguration;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ChangementConditionsPublisher {
    private final RabbitTemplate rabbitTemplate;

    public ChangementConditionsPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(ChangementConditionsEvent event) {
        rabbitTemplate.convertAndSend(
                WeatherRabbitConfiguration.EXCHANGE_NAME,
                WeatherRabbitConfiguration.ROUTING_KEY,
                event);
    }
}
