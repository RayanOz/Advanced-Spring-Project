package fr.cytech.dinnerphilo.graph.dto;

import java.util.List;
import java.util.Map;

/**
 * Requête d'exploration d'un niveau BFS (super-étape BSP) envoyée par le Master à un Worker.
 */
public class ReachabilityStepDto {
    private String jobId;
    private int partitionId;
    private int stepNumber;
    private List<Integer> frontierVertices;
    private Map<Integer, List<Integer>> localAdjacency;

    public ReachabilityStepDto() {}

    public ReachabilityStepDto(String jobId, int partitionId, int stepNumber,
                               List<Integer> frontierVertices,
                               Map<Integer, List<Integer>> localAdjacency) {
        this.jobId = jobId;
        this.partitionId = partitionId;
        this.stepNumber = stepNumber;
        this.frontierVertices = frontierVertices;
        this.localAdjacency = localAdjacency;
    }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public int getPartitionId() { return partitionId; }
    public void setPartitionId(int partitionId) { this.partitionId = partitionId; }
    public int getStepNumber() { return stepNumber; }
    public void setStepNumber(int stepNumber) { this.stepNumber = stepNumber; }
    public List<Integer> getFrontierVertices() { return frontierVertices; }
    public void setFrontierVertices(List<Integer> frontierVertices) { this.frontierVertices = frontierVertices; }
    public Map<Integer, List<Integer>> getLocalAdjacency() { return localAdjacency; }
    public void setLocalAdjacency(Map<Integer, List<Integer>> localAdjacency) { this.localAdjacency = localAdjacency; }
}
