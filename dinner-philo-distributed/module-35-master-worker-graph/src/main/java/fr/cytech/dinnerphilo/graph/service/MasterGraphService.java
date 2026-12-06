package fr.cytech.dinnerphilo.graph.service;

import fr.cytech.dinnerphilo.graph.dto.*;
import fr.cytech.dinnerphilo.graph.model.BigGraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.*;

/**
 * Orchestrateur Master :
 * 1. Partitionne le graphe.
 * 2. Distribue les tâches aux Workers via HTTP.
 * 3. Gère les timeouts, pannes de Workers et résultats tardifs (stragglers) avec idempotence.
 * 4. Exécute également le BFS parallèle (accessibilité distribuée).
 */
@Service
public class MasterGraphService {

    private static final Logger log = LoggerFactory.getLogger(MasterGraphService.class);

    private final GraphPartitioner partitioner;
    private final RestTemplate restTemplate;
    private final ExecutorService dispatchPool = Executors.newCachedThreadPool();

    private final List<String> workerUrls;
    private final long taskTimeoutMs;
    private final int maxRetries;

    public MasterGraphService(
            GraphPartitioner partitioner,
            RestTemplate restTemplate,
            @Value("${graph.workers:http://localhost:8081,http://localhost:8082}") String workersCsv,
            @Value("${graph.task.timeout-ms:2000}") long taskTimeoutMs,
            @Value("${graph.task.max-retries:2}") int maxRetries) {
        this.partitioner = partitioner;
        this.restTemplate = restTemplate;
        this.workerUrls = Arrays.stream(workersCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        this.taskTimeoutMs = taskTimeoutMs;
        this.maxRetries = maxRetries;
    }

    public Map<Integer, Integer> computeDistributedDegrees(BigGraph graph) {
        return computeDistributedDegrees(graph, this.workerUrls);
    }

    public Map<Integer, Integer> computeDistributedDegrees(BigGraph graph, List<String> activeWorkers) {
        if (activeWorkers == null || activeWorkers.isEmpty()) {
            throw new IllegalStateException("Aucun Worker disponible pour exécuter le calcul");
        }

        String jobId = UUID.randomUUID().toString();
        int numPartitions = activeWorkers.size();
        List<GraphPartitionTaskDto> tasks = partitioner.partition(graph, numPartitions, jobId);

        // Table d'idempotence : garantit qu'une partition n'est intégrée qu'une seule fois
        // même si un Worker lent (straggler) répond après la réassignation de la tâche.
        ConcurrentHashMap<Integer, Boolean> committedPartitions = new ConcurrentHashMap<>();
        ConcurrentHashMap<Integer, Integer> globalDegrees = new ConcurrentHashMap<>();

        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            final GraphPartitionTaskDto task = tasks.get(i);
            final int initialWorkerIdx = i % activeWorkers.size();

            CompletableFuture<Void> partitionFuture = executeWithFailover(
                    task,
                    activeWorkers,
                    initialWorkerIdx,
                    committedPartitions,
                    globalDegrees
            );
            futures.add(partitionFuture);
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        return new TreeMap<>(globalDegrees);
    }

    private CompletableFuture<Void> executeWithFailover(
            GraphPartitionTaskDto baseTask,
            List<String> workers,
            int workerIdx,
            ConcurrentHashMap<Integer, Boolean> committedPartitions,
            ConcurrentHashMap<Integer, Integer> globalDegrees) {

        return dispatchAttemptAsync(baseTask, workers.get(workerIdx), 1)
                .handle((result, ex) -> {
                    if (ex == null && result != null) {
                        commitPartitionResult(result, committedPartitions, globalDegrees);
                        return CompletableFuture.<Void>completedFuture(null);
                    }

                    log.warn("Échec ou timeout sur partition {} (Worker {}) : {}. Relance sur un autre Worker...",
                            baseTask.getPartitionId(), workers.get(workerIdx),
                            ex != null ? ex.getMessage() : "résultat nul");

                    return retryOnAlternativeWorkers(
                            baseTask, workers, workerIdx, 2, committedPartitions, globalDegrees
                    );
                })
                .thenCompose(f -> f);
    }

    private CompletableFuture<Void> retryOnAlternativeWorkers(
            GraphPartitionTaskDto baseTask,
            List<String> workers,
            int failedWorkerIdx,
            int attempt,
            ConcurrentHashMap<Integer, Boolean> committedPartitions,
            ConcurrentHashMap<Integer, Integer> globalDegrees) {

        if (committedPartitions.containsKey(baseTask.getPartitionId())) {
            // Un résultat tardif a déjà validé cette partition entre-temps
            return CompletableFuture.completedFuture(null);
        }
        if (attempt > maxRetries + 1) {
            CompletableFuture<Void> failed = new CompletableFuture<>();
            failed.completeExceptionally(new RuntimeException(
                    "Impossible de compléter la partition " + baseTask.getPartitionId() + " après " + attempt + " tentatives"));
            return failed;
        }

        int nextWorkerIdx = (failedWorkerIdx + 1) % workers.size();
        GraphPartitionTaskDto retryTask = new GraphPartitionTaskDto(
                baseTask.getJobId(),
                baseTask.getPartitionId(),
                attempt,
                baseTask.getOwnedVertices(),
                baseTask.getLocalAdjacency()
        );

        return dispatchAttemptAsync(retryTask, workers.get(nextWorkerIdx), attempt)
                .handle((result, ex) -> {
                    if (ex == null && result != null) {
                        commitPartitionResult(result, committedPartitions, globalDegrees);
                        return CompletableFuture.<Void>completedFuture(null);
                    }
                    return retryOnAlternativeWorkers(
                            baseTask, workers, nextWorkerIdx, attempt + 1, committedPartitions, globalDegrees
                    );
                })
                .thenCompose(f -> f);
    }

    private CompletableFuture<DegreeResultDto> dispatchAttemptAsync(
            GraphPartitionTaskDto task, String workerUrl, int attempt) {
        task.setAttempt(attempt);
        return CompletableFuture.supplyAsync(() -> {
            String url = workerUrl + "/worker/tasks/degree";
            return restTemplate.postForObject(url, task, DegreeResultDto.class);
        }, dispatchPool).orTimeout(taskTimeoutMs, TimeUnit.MILLISECONDS);
    }

    private void commitPartitionResult(
            DegreeResultDto result,
            ConcurrentHashMap<Integer, Boolean> committedPartitions,
            ConcurrentHashMap<Integer, Integer> globalDegrees) {
        // putIfAbsent assure qu'un résultat tardif (straggler) est ignoré si la partition est déjà validée
        if (committedPartitions.putIfAbsent(result.getPartitionId(), Boolean.TRUE) == null) {
            globalDegrees.putAll(result.getVertexDegrees());
            log.info("Partition {} validée (tentative {}, worker {})",
                    result.getPartitionId(), result.getAttempt(), result.getWorkerId());
        } else {
            log.info("Résultat tardif ignoré pour partition {} (tentative {})",
                    result.getPartitionId(), result.getAttempt());
        }
    }

    /**
     * Parallélisation du problème d'accessibilité dans un graphe (BFS distribué synchrone BSP).
     * Retourne l'ensemble de tous les sommets atteignables depuis sourceVertex.
     */
    public Set<Integer> computeDistributedReachability(BigGraph graph, int sourceVertex) {
        return computeDistributedReachability(graph, sourceVertex, this.workerUrls);
    }

    public Set<Integer> computeDistributedReachability(BigGraph graph, int sourceVertex, List<String> activeWorkers) {
        if (!graph.getVertices().contains(sourceVertex)) {
            return Collections.emptySet();
        }

        String jobId = UUID.randomUUID().toString();
        int numPartitions = activeWorkers.size();
        List<GraphPartitionTaskDto> partitions = partitioner.partition(graph, numPartitions, jobId);

        Set<Integer> visited = new LinkedHashSet<>();
        visited.add(sourceVertex);
        Set<Integer> currentFrontier = new LinkedHashSet<>();
        currentFrontier.add(sourceVertex);

        int stepNumber = 0;
        while (!currentFrontier.isEmpty()) {
            stepNumber++;
            // Regrouper les sommets de la frontière courante par partition propriétaire
            Map<Integer, List<Integer>> frontierByPartition = new HashMap<>();
            for (Integer v : currentFrontier) {
                int p = Math.floorMod(v, numPartitions);
                frontierByPartition.computeIfAbsent(p, k -> new ArrayList<>()).add(v);
            }

            List<CompletableFuture<ReachabilityStepResultDto>> stepFutures = new ArrayList<>();
            for (Map.Entry<Integer, List<Integer>> entry : frontierByPartition.entrySet()) {
                int p = entry.getKey();
                String workerUrl = activeWorkers.get(p % activeWorkers.size());
                ReachabilityStepDto stepDto = new ReachabilityStepDto(
                        jobId,
                        p,
                        stepNumber,
                        entry.getValue(),
                        partitions.get(p).getLocalAdjacency()
                );

                CompletableFuture<ReachabilityStepResultDto> future = CompletableFuture.supplyAsync(
                        () -> restTemplate.postForObject(
                                workerUrl + "/worker/tasks/reachability-step",
                                stepDto,
                                ReachabilityStepResultDto.class
                        ),
                        dispatchPool
                ).orTimeout(taskTimeoutMs, TimeUnit.MILLISECONDS);

                stepFutures.add(future);
            }

            Set<Integer> nextFrontier = new LinkedHashSet<>();
            for (CompletableFuture<ReachabilityStepResultDto> f : stepFutures) {
                ReachabilityStepResultDto res = f.join();
                if (res != null && res.getDiscoveredNeighbors() != null) {
                    for (Integer neighbor : res.getDiscoveredNeighbors()) {
                        if (visited.add(neighbor)) {
                            nextFrontier.add(neighbor);
                        }
                    }
                }
            }
            currentFrontier = nextFrontier;
        }

        return visited;
    }

    /**
     * Calcul séquentiel de référence pour vérifier l'exactitude et mesurer le speedup.
     */
    public Map<Integer, Integer> computeSequentialDegrees(BigGraph graph) {
        Map<Integer, Integer> degrees = new TreeMap<>();
        for (Integer v : graph.getVertices()) {
            degrees.put(v, graph.getNeighbors(v).size());
        }
        return degrees;
    }

    public BenchmarkReportDto runBenchmark(int numVertices, double edgeProbability, int numWorkersToUse) {
        BigGraph graph = BigGraph.generateRandomGraph(numVertices, edgeProbability, 42L);
        long numEdges = graph.getVertices().stream()
                .mapToLong(v -> graph.getNeighbors(v).size())
                .sum() / 2;

        // Temps séquentiel
        long t0 = System.nanoTime();
        Map<Integer, Integer> seq = computeSequentialDegrees(graph);
        long seqMs = Math.max(1L, (System.nanoTime() - t0) / 1_000_000L);

        // Sous-ensemble de workers demandé
        List<String> subset = new ArrayList<>();
        for (int i = 0; i < numWorkersToUse; i++) {
            subset.add(workerUrls.get(i % workerUrls.size()));
        }

        long t1 = System.nanoTime();
        Map<Integer, Integer> dist = computeDistributedDegrees(graph, subset);
        long distMs = Math.max(1L, (System.nanoTime() - t1) / 1_000_000L);

        if (!seq.equals(dist)) {
            throw new IllegalStateException("Incohérence détectée entre le calcul séquentiel et distribué !");
        }

        return new BenchmarkReportDto(numVertices, numEdges, numWorkersToUse, seqMs, distMs);
    }
}
