package com.example.philosopher_service.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.philosopher_service.model.Philosopher;
import com.example.philosopher_service.service.PhilosopherService;

@RestController
@RequestMapping("/philosopher")
public class PhilosopherController {

    private final PhilosopherService philosopherService;

    public PhilosopherController(PhilosopherService philosopherService) {
        this.philosopherService = philosopherService;
    }

    @GetMapping
    public Philosopher getPhilosopher() {
        return philosopherService.getPhilosopher();
    }

    @PostMapping("/start")
    public ResponseEntity<Map<String, String>> start() {

        boolean started = philosopherService.start();

        if (!started) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Philosopher is already running")
            );
        }

        return ResponseEntity.ok(
                Map.of("message", "Philosopher started successfully")
        );
    }

    @PostMapping("/stop")
    public ResponseEntity<Map<String, String>> stop() {

        philosopherService.stop();

        return ResponseEntity.ok(
                Map.of("message", "Philosopher stopped")
        );
    }

}