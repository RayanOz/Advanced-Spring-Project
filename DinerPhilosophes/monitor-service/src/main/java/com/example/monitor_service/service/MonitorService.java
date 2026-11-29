
package com.example.monitor_service.service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.example.monitor_service.model.Event;

@Service
public class MonitorService {

    private final List<Event> events =
            new CopyOnWriteArrayList<>();

    public void addEvent(Event event) {

        events.add(event);

        System.out.println(
                "Monitor received: Philosopher "
                + event.getPhilosopherId()
                + " | State: "
                + event.getState()
                + " | Logical clock: "
                + event.getLogicalClock()
        );
    }

    public List<Event> getAllEvents() {
        return events;
    }

    public void clearEvents() {
        events.clear();
    }
}
