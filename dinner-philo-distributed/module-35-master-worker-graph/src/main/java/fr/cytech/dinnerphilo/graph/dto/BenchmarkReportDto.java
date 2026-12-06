package fr.cytech.dinnerphilo.graph.dto;

public class BenchmarkReportDto {
    private int numVertices;
    private long numEdges;
    private int workerCount;
    private long sequentialTimeMs;
    private long distributedTimeMs;
    private double speedup;
    private double parallelEfficiency;

    public BenchmarkReportDto(int numVertices, long numEdges, int workerCount,
                              long sequentialTimeMs, long distributedTimeMs) {
        this.numVertices = numVertices;
        this.numEdges = numEdges;
        this.workerCount = workerCount;
        this.sequentialTimeMs = sequentialTimeMs;
        this.distributedTimeMs = distributedTimeMs;
        this.speedup = distributedTimeMs > 0 ? (double) sequentialTimeMs / distributedTimeMs : 0.0;
        this.parallelEfficiency = workerCount > 0 ? this.speedup / workerCount : 0.0;
    }

    public int getNumVertices() { return numVertices; }
    public long getNumEdges() { return numEdges; }
    public int getWorkerCount() { return workerCount; }
    public long getSequentialTimeMs() { return sequentialTimeMs; }
    public long getDistributedTimeMs() { return distributedTimeMs; }
    public double getSpeedup() { return speedup; }
    public double getParallelEfficiency() { return parallelEfficiency; }
}
