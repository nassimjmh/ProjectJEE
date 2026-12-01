package jee.philosophe.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.TimeUnit;

@Component
public class EventPublisher {

    private static final String TOPIC = "philosopher-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    public EventPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
    }

    public void publish(Event event) {
        try {
            String json = jsonMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, String.valueOf(event.philosopherId()), json).get(3, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.err.println("Impossible de publier l'événement dans Kafka : " + e.getMessage());
        }
    }
}
