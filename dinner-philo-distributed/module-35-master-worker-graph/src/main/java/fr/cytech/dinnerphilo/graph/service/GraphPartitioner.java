package fr.cytech.dinnerphilo.graph.service;

import fr.cytech.dinnerphilo.graph.dto.GraphPartitionTaskDto;
import fr.cytech.dinnerphilo.graph.model.BigGraph;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Partitionnement par sommets (Vertex-Owner Partitioning) :
 * Chaque sommet u est attribué de manière déterministe à une partition p = Math.floorMod(u, numPartitions).
 * La partition reçoit la liste d'adjacence complète de ses sommets propriétaires (incluant les voisins externes).
 */
@Component
public class GraphPartitioner {

    public List<GraphPartitionTaskDto> partition(BigGraph graph, int numPartitions, String jobId) {
        if (numPartitions <= 0) {
            throw new IllegalArgumentException("Le nombre de partitions doit être >= 1");
        }

        List<List<Integer>> partitionVertices = new ArrayList<>(numPartitions);
        List<Map<Integer, List<Integer>>> partitionAdj = new ArrayList<>(numPartitions);

        for (int p = 0; p < numPartitions; p++) {
            partitionVertices.add(new ArrayList<>());
            partitionAdj.add(new HashMap<>());
        }

        for (Integer vertex : graph.getVertices()) {
            int p = Math.floorMod(vertex, numPartitions);
            partitionVertices.get(p).add(vertex);
            partitionAdj.get(p).put(vertex, new ArrayList<>(graph.getNeighbors(vertex)));
        }

        List<GraphPartitionTaskDto> tasks = new ArrayList<>(numPartitions);
        for (int p = 0; p < numPartitions; p++) {
            tasks.add(new GraphPartitionTaskDto(
                    jobId,
                    p,
                    1,
                    partitionVertices.get(p),
                    partitionAdj.get(p)
            ));
        }
        return tasks;
    }
}
