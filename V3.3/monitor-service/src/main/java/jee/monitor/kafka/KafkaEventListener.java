package jee.monitor.kafka;

import jee.monitor.Event;
import jee.monitor.MonitorController;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class KafkaEventListener {

    private final MonitorController monitorController;
    private final JsonMapper jsonMapper;

    public KafkaEventListener(MonitorController monitorController, JsonMapper jsonMapper) {
        this.monitorController = monitorController;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "philosopher-events", groupId = "monitor")
    public void receive(String json) {
        monitorController.receiveEvent(jsonMapper.readValue(json, Event.class));
    }
}
