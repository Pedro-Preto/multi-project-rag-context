package microservice.rag.app.service.infrastructure;

import ai.djl.huggingface.tokenizers.Encoding;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;

@Component
public class HuggingFaceTokenizer implements Tokenizer {

    @Value("${rag.tokenizer-path:c:/dev/tokenizer}")
    private String tokenizerPath;

    private ai.djl.huggingface.tokenizers.HuggingFaceTokenizer tokenizer;

    @PostConstruct
    public void init() {
        tokenizer = ai.djl.huggingface.tokenizers.HuggingFaceTokenizer.newInstance(tokenizerPath);
    }

    @Override
    public TokenizationResult tokenize(String text) {
        if (text == null || text.isBlank()) {
            return TokenizationResult.builder()
                    .tokens(List.of())
                    .tokenIds(new long[0])
                    .build();
        }
        Encoding encoding = tokenizer.encode(text);
        return TokenizationResult.builder()
                .tokens(encoding.getTokens())
                .tokenIds(encoding.getIds())
                .build();
    }
}
