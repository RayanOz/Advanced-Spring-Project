
package com.example.supervisor_service.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.supervisor_service.model.Fork;
import com.example.supervisor_service.service.SupervisorService;

@RestController
@RequestMapping("/forks")
public class SupervisorController {

    private final SupervisorService supervisorService;

    public SupervisorController(SupervisorService supervisorService) {
        this.supervisorService = supervisorService;
    }

    @GetMapping
    public Map<Integer, Fork> getAllForks() {
        return supervisorService.getAllForks();
    }

    @GetMapping("/{id}/available")
    public boolean isAvailable(@PathVariable int id) {
        return supervisorService.isAvailable(id);
    }

    // Acquire one fork
    @PostMapping("/{id}/acquire")
    public ResponseEntity<String> acquireFork(@PathVariable int id) {

        boolean success = supervisorService.acquireFork(id);

        if (success) {
            return ResponseEntity.ok("Fork " + id + " acquired");
        }

        return ResponseEntity.badRequest()
                .body("Fork " + id + " is not available");
    }

    // Release one fork
    @PostMapping("/{id}/release")
    public ResponseEntity<String> releaseFork(@PathVariable int id) {

        supervisorService.releaseFork(id);

        return ResponseEntity.ok("Fork " + id + " released");
    }

    // Acquire two forks
    @PostMapping("/{firstId}/{secondId}/acquire")
    public ResponseEntity<String> acquirePair(
            @PathVariable int firstId,
            @PathVariable int secondId) {

        boolean success =
                supervisorService.acquirePair(firstId, secondId);

        if (success) {
            return ResponseEntity.ok(
                "Forks " + firstId + " and "
                + secondId + " acquired together"
            );
        }

        return ResponseEntity.badRequest().body(
            "Cannot acquire both forks"
        );
    }

    // Release two forks
    @PostMapping("/{firstId}/{secondId}/release")
    public ResponseEntity<String> releasePair(
            @PathVariable int firstId,
            @PathVariable int secondId) {

        supervisorService.releasePair(firstId, secondId);

        return ResponseEntity.ok(
            "Forks " + firstId + " and "
            + secondId + " released together"
        );
    }
}
