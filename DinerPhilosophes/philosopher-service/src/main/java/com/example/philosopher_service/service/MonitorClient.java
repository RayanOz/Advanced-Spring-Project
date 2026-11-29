
package com.example.philosopher_service.service;

import com.example.philosopher_service.model.Event;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class MonitorClient {

    private final RestTemplate restTemplate;

    public MonitorClient() {
        this.restTemplate = new RestTemplate();
    }

    public void sendEvent(Event event) {

        String url = "http://localhost:8090/events";

        try {
            restTemplate.postForObject(url, event, String.class);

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
