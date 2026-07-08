package microservice.rag.app.service.graph;

import lombok.extern.slf4j.Slf4j;
import microservice.rag.app.model.GraphEdge;
import microservice.rag.app.model.GraphNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@Slf4j
public class InMemoryKnowledgeGraph implements KnowledgeGraph {

    private final Map<String, GraphNode> nodes = new HashMap<>();
    private final List<GraphEdge> edges = new ArrayList<>();

    @Override
    public void addNode(GraphNode node) {
        nodes.put(node.getId(), node);
    }

    @Override
    public void addEdge(GraphEdge edge) {
        edges.add(edge);
    }

    @Override
    public List<GraphNode> allNodes() {
        return new ArrayList<>(nodes.values());
    }

    @Override
    public List<GraphEdge> allEdges() {
        return new ArrayList<>(edges);
    }

    @Override
    public List<GraphNode> neighbours(String nodeId) {
        return neighbours(nodeId, null);
    }

    @Override
    public List<GraphNode> neighbours(String nodeId, String relation) {
        return edges.stream()
                .filter(edge -> (edge.getSource().equals(nodeId) || edge.getTarget().equals(nodeId))
                        && (relation == null || edge.getRelation().equalsIgnoreCase(relation)))
                .flatMap(edge -> Stream.of(nodes.get(edge.getSource()), nodes.get(edge.getTarget())))
                .filter(node -> node != null && !node.getId().equals(nodeId))
                .distinct()
                .collect(Collectors.toList());
    }
}

