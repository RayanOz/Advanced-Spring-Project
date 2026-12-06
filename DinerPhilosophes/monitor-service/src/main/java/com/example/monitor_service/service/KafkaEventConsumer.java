package com.example.monitor_service.service;

import com.example.monitor_service.model.Event;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventConsumer {

    private final MonitorService monitorService;

    public KafkaEventConsumer(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @KafkaListener(
            topics = "${kafka.topic.events:philosopher-events}",
            groupId = "${spring.kafka.consumer.group-id:monitor-group}"
    )
    public void consumeEvent(Event event) {
        monitorService.addEvent(event);
    }
}