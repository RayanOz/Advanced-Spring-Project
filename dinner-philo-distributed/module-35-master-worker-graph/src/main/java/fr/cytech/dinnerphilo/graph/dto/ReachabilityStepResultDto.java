package fr.cytech.dinnerphilo.graph.dto;

import java.util.Set;

/**
 * Ensemble des sommets voisins découverts par un Worker lors d'une super-étape BFS.
 */
public class ReachabilityStepResultDto {
    private String jobId;
    private int partitionId;
    private int stepNumber;
    private Set<Integer> discoveredNeighbors;

    public ReachabilityStepResultDto() {}

    public ReachabilityStepResultDto(String jobId, int partitionId, int stepNumber, Set<Integer> discoveredNeighbors) {
        this.jobId = jobId;
        this.partitionId = partitionId;
        this.stepNumber = stepNumber;
        this.discoveredNeighbors = discoveredNeighbors;
    }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public int getPartitionId() { return partitionId; }
    public void setPartitionId(int partitionId) { this.partitionId = partitionId; }
    public int getStepNumber() { return stepNumber; }
    public void setStepNumber(int stepNumber) { this.stepNumber = stepNumber; }
    public Set<Integer> getDiscoveredNeighbors() { return discoveredNeighbors; }
    public void setDiscoveredNeighbors(Set<Integer> discoveredNeighbors) { this.discoveredNeighbors = discoveredNeighbors; }
}
