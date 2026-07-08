package microservice.rag.app.service.infrastructure;

public interface EmbeddingProvider {

    float[] embed(String content);
}

