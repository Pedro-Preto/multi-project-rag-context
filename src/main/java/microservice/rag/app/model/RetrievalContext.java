package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class RetrievalContext {

    private final List<SemanticChunk> chunks;
    private final List<GraphNode> nodes;
}

