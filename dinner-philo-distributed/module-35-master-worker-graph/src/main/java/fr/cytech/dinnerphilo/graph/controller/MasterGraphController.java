package fr.cytech.dinnerphilo.graph.controller;

import fr.cytech.dinnerphilo.graph.dto.BenchmarkReportDto;
import fr.cytech.dinnerphilo.graph.model.BigGraph;
import fr.cytech.dinnerphilo.graph.service.MasterGraphService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/master")
public class MasterGraphController {

    private final MasterGraphService masterGraphService;

    public MasterGraphController(MasterGraphService masterGraphService) {
        this.masterGraphService = masterGraphService;
    }

    /**
     * Reçoit un graphe sous forme de listes d'adjacence et calcule le degré de chaque nœud en parallèle.
     */
    @PostMapping("/degrees")
    public Map<Integer, Integer> computeDegrees(@RequestBody Map<Integer, List<Integer>> adjacencyPayload) {
        BigGraph graph = buildGraphFromPayload(adjacencyPayload);
        return masterGraphService.computeDistributedDegrees(graph);
    }

    /**
     * Calcule l'ensemble des sommets accessibles depuis sourceVertex via BFS parallèle distribué.
     */
    @PostMapping("/reachability/{sourceVertex}")
    public Set<Integer> computeReachability(@PathVariable int sourceVertex,
                                            @RequestBody Map<Integer, List<Integer>> adjacencyPayload) {
        BigGraph graph = buildGraphFromPayload(adjacencyPayload);
        return masterGraphService.computeDistributedReachability(graph, sourceVertex);
    }

    /**
     * Lance une évaluation comparative (séquentiel vs distribué).
     */
    @PostMapping("/benchmark")
    public BenchmarkReportDto benchmark(@RequestParam(defaultValue = "2000") int vertices,
                                        @RequestParam(defaultValue = "0.05") double probability,
                                        @RequestParam(defaultValue = "3") int workers) {
        return masterGraphService.runBenchmark(vertices, probability, workers);
    }

    private BigGraph buildGraphFromPayload(Map<Integer, List<Integer>> adjacencyPayload) {
        BigGraph graph = new BigGraph(false);
        adjacencyPayload.forEach((u, neighbors) -> {
            graph.addVertex(u);
            if (neighbors != null) {
                for (Integer v : neighbors) {
                    graph.addEdge(u, v);
                }
            }
        });
        return graph;
    }
}
