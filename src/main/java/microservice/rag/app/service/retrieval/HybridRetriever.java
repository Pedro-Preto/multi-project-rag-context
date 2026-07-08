package microservice.rag.app.service.retrieval;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.GraphNode;
import microservice.rag.app.model.RetrievalContext;
import microservice.rag.app.model.SemanticChunk;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class HybridRetriever {

    private final GraphRetriever graphRetriever;
    private final VectorRetriever vectorRetriever;

    public RetrievalContext retrieve(String query) {
        List<GraphNode> graphNodes = graphRetriever.retrieve(query);
        List<SemanticChunk> chunks = vectorRetriever.retrieve(query);
        return RetrievalContext.builder()
                .nodes(new ArrayList<>(graphNodes))
                .chunks(new ArrayList<>(chunks))
                .build();
    }
}

