package com.ghalia.irrigation.meteoservice.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

import com.ghalia.irrigation.meteoservice.config.WeatherRabbitConfiguration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@ExtendWith(MockitoExtension.class)
class ChangementConditionsPublisherTest {
    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private ChangementConditionsPublisher publisher;

    @Test
    void publishesVersionedEventToWeatherExchange() {
        ChangementConditionsEvent event =
                new ChangementConditionsEvent(1, 7L, LocalDate.of(2026, 12, 29), 2.5, 34, 15);

        publisher.publier(event);

        verify(rabbitTemplate).convertAndSend(
                WeatherRabbitConfiguration.EXCHANGE_NAME,
                WeatherRabbitConfiguration.ROUTING_KEY,
                event);
    }

    @Test
    void registersPublisherForAfterCommitPhase() throws NoSuchMethodException {
        TransactionalEventListener listener = ChangementConditionsPublisher.class
                .getMethod("publier", ChangementConditionsEvent.class)
                .getAnnotation(TransactionalEventListener.class);

        assertEquals(TransactionPhase.AFTER_COMMIT, listener.phase());
    }
}
