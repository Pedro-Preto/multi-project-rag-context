package microservice.rag.app.service.infrastructure;

import microservice.rag.app.model.SemanticChunk;

import java.util.List;

public interface VectorRepository {

    void save(SemanticChunk chunk, float[] embedding);

    List<SemanticChunk> search(String query, int limit);
}

