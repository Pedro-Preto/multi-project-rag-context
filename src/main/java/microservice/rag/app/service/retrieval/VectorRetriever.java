package microservice.rag.app.service.retrieval;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import microservice.rag.app.service.infrastructure.VectorRepository;
import microservice.rag.app.model.SemanticChunk;

import java.util.List;

@Component
@RequiredArgsConstructor
public class VectorRetriever {

    private final VectorRepository vectorRepository;

    @Value("${rag.vector-search-limit:10}")
    private int vectorSearchLimit;

    public List<SemanticChunk> retrieve(String query) {
        return vectorRepository.search(query, vectorSearchLimit);
    }
}

