package com.example.philosopher_service.service;

import com.example.philosopher_service.model.Event;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class MonitorClient {

    private final RestTemplate restTemplate;
    private final KafkaTemplate<String, Event> kafkaTemplate;
    private final boolean kafkaEnabled;

    @Value("${monitor.url:http://localhost:8090/events}")
    private String monitorUrl = "http://localhost:8090/events";

    @Value("${kafka.topic.events:philosopher-events}")
    private String eventsTopic = "philosopher-events";

    // Constructeur sans argument utilisé par les tests unitaires existants
    public MonitorClient() {
        this(null, false);
    }

    @Autowired
    public MonitorClient(
            @Autowired(required = false) KafkaTemplate<String, Event> kafkaTemplate,
            @Value("${kafka.enabled:false}") boolean kafkaEnabled) {
        this.restTemplate = new RestTemplate();
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void sendEvent(Event event) {
        // Mode asynchrone Kafka
        if (kafkaEnabled && kafkaTemplate != null) {
            String key = String.valueOf(event.getPhilosopherId());
            kafkaTemplate.send(eventsTopic, key, event)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            System.out.println(
                                    "Event sent to Kafka [" + eventsTopic + "]: Philosopher "
                                    + event.getPhilosopherId() + " - " + event.getState()
                            );
                        } else {
                            System.out.println("Kafka broker unreachable: " + ex.getMessage());
                        }
                    });
            return;
        }

        // Mode HTTP synchrone (fallback / tests locaux)
        try {
            restTemplate.postForObject(monitorUrl, event, String.class);
            System.out.println(
                "Event sent to Monitor: Philosopher "
                + event.getPhilosopherId()
                + " - " + event.getState()
            );
        } catch (RestClientException e) {
            System.out.println(
                "Monitor is unavailable. Event not sent: "
                + e.getMessage()
            );
        }
    }
}