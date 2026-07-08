package microservice.rag.app.service.graph;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.AnalysisResult;
import microservice.rag.app.model.GraphEdge;
import microservice.rag.app.model.GraphNode;
import microservice.rag.app.model.enums.NodeType;
import microservice.rag.app.model.ServiceDependency;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class KnowledgeGraphBuilder {

    private final KnowledgeGraph graph;

    public void addServiceAnalysis(AnalysisResult result) {
        GraphNode serviceNode = GraphNode.builder()
                .id(result.getServiceName())
                .type(NodeType.MICROSERVICE)
                .attributes(Map.of(
                        "name", result.getServiceName(),
                        "endpointCount", String.valueOf(result.getEndpoints().size()),
                        "topicCount", String.valueOf(result.getKafkaTopics().size())
                ))
                .build();
        graph.addNode(serviceNode);

        result.getEndpoints().forEach(endpoint -> {
            String endpointId = result.getServiceName() + ":" + endpoint.getMethod() + " " + endpoint.getPath();
            graph.addNode(GraphNode.builder()
                    .id(endpointId)
                    .type(NodeType.ENDPOINT)
                    .attributes(Map.of(
                            "path", endpoint.getPath(),
                            "method", endpoint.getMethod(),
                            "controller", endpoint.getController()
                    ))
                    .build());
            graph.addEdge(GraphEdge.builder()
                    .source(result.getServiceName())
                    .target(endpointId)
                    .relation("EXPOSES")
                    .build());
        });

        result.getDependencies().forEach(dependency -> {
            graph.addNode(GraphNode.builder()
                    .id(dependency.getTargetService())
                    .type(NodeType.MICROSERVICE)
                    .attributes(Map.of("name", dependency.getTargetService()))
                    .build());
            graph.addEdge(GraphEdge.builder()
                    .source(dependency.getSourceService())
                    .target(dependency.getTargetService())
                    .relation(dependency.getType().name())
                    .build());
        });

        Set<String> producedTopics = result.getProducedKafkaTopics() == null ? Set.of() : result.getProducedKafkaTopics();
        Set<String> consumedTopics = result.getConsumedKafkaTopics() == null ? Set.of() : result.getConsumedKafkaTopics();

        producedTopics.forEach(topic -> addTopicRelation(result.getServiceName(), topic, "PUBLISHES"));
        consumedTopics.forEach(topic -> addTopicRelation(result.getServiceName(), topic, "CONSUMES"));
    }

    private void addTopicRelation(String serviceName, String topic, String relation) {
        graph.addNode(GraphNode.builder()
                .id(topic)
                .type(NodeType.TOPIC)
                .attributes(Map.of("topic", topic))
                .build());
        graph.addEdge(GraphEdge.builder()
                .source(serviceName)
                .target(topic)
                .relation(relation)
                .build());
    }

    public List<GraphNode> searchNodes(String query, NodeType... types) {
        String normalizedQuery = query == null ? "" : query.toLowerCase().trim();
        String[] tokens = normalizedQuery.isBlank() ? new String[0] : normalizedQuery.split("\\s+");
        return graph.allNodes().stream()
                .filter(node -> filterByType(node, types))
                .filter(node -> matchesQuery(node, normalizedQuery, tokens))
                .collect(Collectors.toList());
    }

    public List<GraphNode> searchNodes(String query) {
        return searchNodes(query, new NodeType[0]);
    }

    private boolean filterByType(GraphNode node, NodeType[] types) {
        if (types == null || types.length == 0) {
            return true;
        }
        for (NodeType type : types) {
            if (node.getType() == type) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesQuery(GraphNode node, String normalizedQuery, String[] tokens) {
        if (tokens.length == 0) {
            return true;
        }
        String id = node.getId() == null ? "" : node.getId().toLowerCase();
        String type = node.getType() == null ? "" : node.getType().name().toLowerCase();
        String attributes = node.getAttributes().values().stream()
                .map(value -> value == null ? "" : value.toLowerCase())
                .collect(Collectors.joining(" "));

        for (String token : tokens) {
            if (!id.contains(token) && !type.contains(token) && !attributes.contains(token)) {
                return false;
            }
        }
        return true;
    }
}

