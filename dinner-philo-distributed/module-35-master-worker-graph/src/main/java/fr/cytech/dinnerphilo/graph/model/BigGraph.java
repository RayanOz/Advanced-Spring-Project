package fr.cytech.dinnerphilo.graph.model;

import java.util.*;

/**
 * Représentation d'un grand graphe sous forme de listes d'adjacence.
 */
public class BigGraph {
    private final Map<Integer, Set<Integer>> adjacency = new HashMap<>();
    private final boolean directed;

    public BigGraph() {
        this(false);
    }

    public BigGraph(boolean directed) {
        this.directed = directed;
    }

    public void addVertex(int v) {
        adjacency.computeIfAbsent(v, k -> new LinkedHashSet<>());
    }

    public void addEdge(int u, int v) {
        addVertex(u);
        addVertex(v);
        adjacency.get(u).add(v);
        if (!directed && u != v) {
            adjacency.get(v).add(u);
        }
    }

    public Set<Integer> getVertices() {
        return Collections.unmodifiableSet(adjacency.keySet());
    }

    public Set<Integer> getNeighbors(int u) {
        return adjacency.getOrDefault(u, Collections.emptySet());
    }

    public Map<Integer, Set<Integer>> getAdjacency() {
        return adjacency;
    }

    public boolean isDirected() {
        return directed;
    }

    /**
     * Génère un graphe aléatoire d'Erdős–Rényi G(n, p) reproductible pour les benchmarks.
     */
    public static BigGraph generateRandomGraph(int numVertices, double edgeProbability, long seed) {
        BigGraph graph = new BigGraph(false);
        Random random = new Random(seed);
        for (int i = 0; i < numVertices; i++) {
            graph.addVertex(i);
        }
        for (int u = 0; u < numVertices; u++) {
            for (int v = u + 1; v < numVertices; v++) {
                if (random.nextDouble() < edgeProbability) {
                    graph.addEdge(u, v);
                }
            }
        }
        return graph;
    }
}
