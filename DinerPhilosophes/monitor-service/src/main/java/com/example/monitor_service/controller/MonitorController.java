
package com.example.monitor_service.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.monitor_service.model.Event;
import com.example.monitor_service.service.MonitorService;

@RestController
@RequestMapping("/events")
public class MonitorController {

    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @PostMapping
    public String receiveEvent(@RequestBody Event event) {

        monitorService.addEvent(event);

        return "Event received";
    }

    @GetMapping
    public List<Event> getAllEvents() {
        return monitorService.getAllEvents();
    }

    @PostMapping("/clear")
    public String clearEvents() {

        monitorService.clearEvents();

        return "Events cleared";
    }
}
