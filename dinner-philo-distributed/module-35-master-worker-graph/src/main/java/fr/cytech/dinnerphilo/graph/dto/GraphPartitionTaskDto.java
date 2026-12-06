package fr.cytech.dinnerphilo.graph.dto;

import java.util.List;
import java.util.Map;

/**
 * Tâche envoyée par le Master à un Worker pour une partition de sommets.
 */
public class GraphPartitionTaskDto {
    private String jobId;
    private int partitionId;
    private int attempt;
    private List<Integer> ownedVertices;
    // Liste d'adjacence locale des sommets propriétaires (inclut les voisins externes / halo)
    private Map<Integer, List<Integer>> localAdjacency;

    public GraphPartitionTaskDto() {}

    public GraphPartitionTaskDto(String jobId, int partitionId, int attempt,
                                 List<Integer> ownedVertices,
                                 Map<Integer, List<Integer>> localAdjacency) {
        this.jobId = jobId;
        this.partitionId = partitionId;
        this.attempt = attempt;
        this.ownedVertices = ownedVertices;
        this.localAdjacency = localAdjacency;
    }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public int getPartitionId() { return partitionId; }
    public void setPartitionId(int partitionId) { this.partitionId = partitionId; }
    public int getAttempt() { return attempt; }
    public void setAttempt(int attempt) { this.attempt = attempt; }
    public List<Integer> getOwnedVertices() { return ownedVertices; }
    public void setOwnedVertices(List<Integer> ownedVertices) { this.ownedVertices = ownedVertices; }
    public Map<Integer, List<Integer>> getLocalAdjacency() { return localAdjacency; }
    public void setLocalAdjacency(Map<Integer, List<Integer>> localAdjacency) { this.localAdjacency = localAdjacency; }
}
