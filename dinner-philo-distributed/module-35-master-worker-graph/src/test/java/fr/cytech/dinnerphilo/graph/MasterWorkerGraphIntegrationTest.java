package fr.cytech.dinnerphilo.graph;

import fr.cytech.dinnerphilo.graph.dto.BenchmarkReportDto;
import fr.cytech.dinnerphilo.graph.model.BigGraph;
import fr.cytech.dinnerphilo.graph.service.MasterGraphService;
import fr.cytech.dinnerphilo.graph.service.WorkerGraphService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class MasterWorkerGraphIntegrationTest {

    @Test
    void testDistributedDegreesFaultToleranceAndParallelReachability() {
        // Démarrage de 3 Workers sur les ports 8181, 8182, 8183 et d'un Master sur 8180
        ConfigurableApplicationContext w1 = new SpringApplicationBuilder(Module35MasterWorkerGraphApplication.class)
                .run("--server.port=8181", "--philosopher.id=1", "--philosopher.role=WORKER");
        ConfigurableApplicationContext w2 = new SpringApplicationBuilder(Module35MasterWorkerGraphApplication.class)
                .run("--server.port=8182", "--philosopher.id=2", "--philosopher.role=WORKER");
        ConfigurableApplicationContext w3 = new SpringApplicationBuilder(Module35MasterWorkerGraphApplication.class)
                .run("--server.port=8183", "--philosopher.id=3", "--philosopher.role=WORKER");
        ConfigurableApplicationContext masterCtx = new SpringApplicationBuilder(Module35MasterWorkerGraphApplication.class)
                .run("--server.port=8180",
                        "--philosopher.id=0",
                        "--philosopher.role=MASTER",
                        "--graph.workers=http://localhost:8181,http://localhost:8182,http://localhost:8183",
                        "--graph.task.timeout-ms=800",
                        "--graph.task.max-retries=2");

        try {
            MasterGraphService master = masterCtx.getBean(MasterGraphService.class);
            WorkerGraphService worker2 = w2.getBean(WorkerGraphService.class);
            WorkerGraphService worker3 = w3.getBean(WorkerGraphService.class);

            // 1. Vérification du calcul exact des degrés (sans double comptage sur les arêtes inter-partitions)
            BigGraph graph = BigGraph.generateRandomGraph(150, 0.15, 123L);
            Map<Integer, Integer> expectedDegrees = master.computeSequentialDegrees(graph);
            Map<Integer, Integer> distributedDegrees = master.computeDistributedDegrees(graph);
            assertEquals(expectedDegrees, distributedDegrees,
                    "Les degrés distribués doivent correspondre exactement au calcul séquentiel");

            // 2. Test de tolérance aux pannes : Worker 2 tombe en panne (503) et Worker 3 est ralenti (straggler)
            worker2.setHealthy(false);
            worker3.setArtificialDelayMs(1200L); // > timeout de 800ms -> déclenche réassignation vers Worker 1

            Map<Integer, Integer> resilientDegrees = master.computeDistributedDegrees(graph);
            assertEquals(expectedDegrees, resilientDegrees,
                    "Malgré la panne de Worker 2 et la lenteur de Worker 3, le résultat final doit rester exact");

            // Restauration des Workers
            worker2.setHealthy(true);
            worker3.setArtificialDelayMs(0L);

            // 3. Test d'accessibilité parallèle (BSP BFS) sur deux composantes connexes distinctes
            BigGraph disconnectedGraph = new BigGraph(false);
            // Composante A : 0 - 1 - 2 - 3
            disconnectedGraph.addEdge(0, 1);
            disconnectedGraph.addEdge(1, 2);
            disconnectedGraph.addEdge(2, 3);
            // Composante B isolée : 4 - 5
            disconnectedGraph.addEdge(4, 5);

            Set<Integer> reachableFrom0 = master.computeDistributedReachability(disconnectedGraph, 0);
            assertEquals(Set.of(0, 1, 2, 3), reachableFrom0);
            assertFalse(reachableFrom0.contains(4));

            // 4. Évaluation des performances (Benchmark)
            BenchmarkReportDto report1 = master.runBenchmark(600, 0.1, 1);
            BenchmarkReportDto report3 = master.runBenchmark(600, 0.1, 3);
            assertEquals(600, report3.getNumVertices());
            assertTrue(report1.getDistributedTimeMs() > 0 && report3.getDistributedTimeMs() > 0);
        } finally {
            masterCtx.close();
            w3.close();
            w2.close();
            w1.close();
        }
    }
}
