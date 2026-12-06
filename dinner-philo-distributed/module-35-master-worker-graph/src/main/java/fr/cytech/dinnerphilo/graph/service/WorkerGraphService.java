package fr.cytech.dinnerphilo.graph.service;

import fr.cytech.dinnerphilo.graph.dto.DegreeResultDto;
import fr.cytech.dinnerphilo.graph.dto.GraphPartitionTaskDto;
import fr.cytech.dinnerphilo.graph.dto.ReachabilityStepDto;
import fr.cytech.dinnerphilo.graph.dto.ReachabilityStepResultDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Logique exécutée par un philosophe jouant le rôle de Worker.
 */
@Service
public class WorkerGraphService {

    @Value("${philosopher.id:1}")
    private int workerId;

    // Cache local de la sous-partition chargée pour éviter de retransmettre le graphe à chaque étape BFS
    private final Map<Integer, Map<Integer, List<Integer>>> storedPartitions = new ConcurrentHashMap<>();

    // Paramètres de simulation de pannes/lenteurs pour les tests de résilience
    private final AtomicBoolean healthy = new AtomicBoolean(true);
    private final AtomicLong artificialDelayMs = new AtomicLong(0L);

    public void setHealthy(boolean healthy) {
        this.healthy.set(healthy);
    }

    public boolean isHealthy() {
        return healthy.get();
    }

    public void setArtificialDelayMs(long delayMs) {
        this.artificialDelayMs.set(delayMs);
    }

    public DegreeResultDto computePartitionDegrees(GraphPartitionTaskDto task) {
        checkAvailabilityAndSimulateLatency();

        long start = System.nanoTime();
        storedPartitions.put(task.getPartitionId(), task.getLocalAdjacency());

        Map<Integer, Integer> degrees = new HashMap<>();
        // Règle anti-double comptage : le Worker ne calcule le degré QUE de ses sommets propriétaires
        for (Integer ownedVertex : task.getOwnedVertices()) {
            List<Integer> neighbors = task.getLocalAdjacency()
                    .getOrDefault(ownedVertex, Collections.emptyList());
            degrees.put(ownedVertex, neighbors.size());
        }

        long durationMs = (System.nanoTime() - start) / 1_000_000L;
        return new DegreeResultDto(
                task.getJobId(),
                task.getPartitionId(),
                task.getAttempt(),
                workerId,
                degrees,
                durationMs
        );
    }

    public ReachabilityStepResultDto expandFrontierStep(ReachabilityStepDto step) {
        checkAvailabilityAndSimulateLatency();

        Map<Integer, List<Integer>> adj = step.getLocalAdjacency() != null
                ? step.getLocalAdjacency()
                : storedPartitions.getOrDefault(step.getPartitionId(), Collections.emptyMap());

        Set<Integer> discovered = new HashSet<>();
        if (step.getFrontierVertices() != null) {
            for (Integer u : step.getFrontierVertices()) {
                discovered.addAll(adj.getOrDefault(u, Collections.emptyList()));
            }
        }

        return new ReachabilityStepResultDto(
                step.getJobId(),
                step.getPartitionId(),
                step.getStepNumber(),
                discovered
        );
    }

    private void checkAvailabilityAndSimulateLatency() {
        if (!healthy.get()) {
            throw new IllegalStateException("Worker " + workerId + " indisponible (panne simulée)");
        }
        long delay = artificialDelayMs.get();
        if (delay > 0) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Worker interrompu pendant le traitement", e);
            }
        }
    }
}
