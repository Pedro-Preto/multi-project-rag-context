package microservice.rag.app.service.retrieval;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import microservice.rag.app.service.graph.KnowledgeGraphBuilder;
import microservice.rag.app.model.GraphNode;
import microservice.rag.app.model.enums.NodeType;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GraphRetriever {

    private final KnowledgeGraphBuilder graphBuilder;

    public List<GraphNode> retrieve(String query) {
        return graphBuilder.searchNodes(query);
    }

    public List<GraphNode> retrieve(String query, NodeType... types) {
        return graphBuilder.searchNodes(query, types);
    }
}

