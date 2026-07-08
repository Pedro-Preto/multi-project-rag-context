package microservice.rag.app.service.infrastructure;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InMemoryEmbeddingProvider implements EmbeddingProvider {

    private final Tokenizer tokenizer;
    private final OnnxEmbedder onnxEmbedder;

    @Override
    public float[] embed(String content) {
        TokenizationResult tokenizationResult = tokenizer.tokenize(content == null ? "" : content);
        return onnxEmbedder.embed(tokenizationResult);
    }
}

