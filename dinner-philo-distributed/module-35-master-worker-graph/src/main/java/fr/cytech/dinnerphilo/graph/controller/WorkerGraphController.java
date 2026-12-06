package fr.cytech.dinnerphilo.graph.controller;

import fr.cytech.dinnerphilo.graph.dto.DegreeResultDto;
import fr.cytech.dinnerphilo.graph.dto.GraphPartitionTaskDto;
import fr.cytech.dinnerphilo.graph.dto.ReachabilityStepDto;
import fr.cytech.dinnerphilo.graph.dto.ReachabilityStepResultDto;
import fr.cytech.dinnerphilo.graph.service.WorkerGraphService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/worker")
public class WorkerGraphController {

    private final WorkerGraphService workerGraphService;

    public WorkerGraphController(WorkerGraphService workerGraphService) {
        this.workerGraphService = workerGraphService;
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        if (!workerGraphService.isHealthy()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("DOWN");
        }
        return ResponseEntity.ok("UP");
    }

    @PostMapping("/tasks/degree")
    public ResponseEntity<DegreeResultDto> computeDegree(@RequestBody GraphPartitionTaskDto task) {
        try {
            return ResponseEntity.ok(workerGraphService.computePartitionDegrees(task));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    @PostMapping("/tasks/reachability-step")
    public ResponseEntity<ReachabilityStepResultDto> computeReachabilityStep(@RequestBody ReachabilityStepDto step) {
        try {
            return ResponseEntity.ok(workerGraphService.expandFrontierStep(step));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    // Endpoints d'administration pour injecter des pannes ou des délais en test
    @PostMapping("/fault/healthy/{healthy}")
    public void setHealthy(@PathVariable boolean healthy) {
        workerGraphService.setHealthy(healthy);
    }

    @PostMapping("/fault/delay/{delayMs}")
    public void setDelay(@PathVariable long delayMs) {
        workerGraphService.setArtificialDelayMs(delayMs);
    }
}
