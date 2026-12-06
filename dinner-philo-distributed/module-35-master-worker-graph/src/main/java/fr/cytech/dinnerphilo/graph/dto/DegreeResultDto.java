package fr.cytech.dinnerphilo.graph.dto;

import java.util.Map;

/**
 * Résultat partiel retourné par un Worker contenant le degré de chaque sommet propriétaire.
 */
public class DegreeResultDto {
    private String jobId;
    private int partitionId;
    private int attempt;
    private int workerId;
    private Map<Integer, Integer> vertexDegrees;
    private long computeDurationMs;

    public DegreeResultDto() {}

    public DegreeResultDto(String jobId, int partitionId, int attempt, int workerId,
                           Map<Integer, Integer> vertexDegrees, long computeDurationMs) {
        this.jobId = jobId;
        this.partitionId = partitionId;
        this.attempt = attempt;
        this.workerId = workerId;
        this.vertexDegrees = vertexDegrees;
        this.computeDurationMs = computeDurationMs;
    }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public int getPartitionId() { return partitionId; }
    public void setPartitionId(int partitionId) { this.partitionId = partitionId; }
    public int getAttempt() { return attempt; }
    public void setAttempt(int attempt) { this.attempt = attempt; }
    public int getWorkerId() { return workerId; }
    public void setWorkerId(int workerId) { this.workerId = workerId; }
    public Map<Integer, Integer> getVertexDegrees() { return vertexDegrees; }
    public void setVertexDegrees(Map<Integer, Integer> vertexDegrees) { this.vertexDegrees = vertexDegrees; }
    public long getComputeDurationMs() { return computeDurationMs; }
    public void setComputeDurationMs(long computeDurationMs) { this.computeDurationMs = computeDurationMs; }
}
