package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class LlmContext {

    private final String query;
    private final String prompt;
    private final List<SemanticChunk> chunks;
    private final List<GraphNode> graphNodes;
    private final List<GraphEdge> graphEdges;
}

