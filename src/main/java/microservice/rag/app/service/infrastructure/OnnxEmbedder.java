package microservice.rag.app.service.infrastructure;

public interface OnnxEmbedder {

    float[] embed(TokenizationResult tokenizationResult);

}
