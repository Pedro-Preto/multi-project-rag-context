package microservice.rag.app.service.infrastructure;

import microservice.rag.app.model.SemanticChunk;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class InMemoryVectorRepository implements VectorRepository {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("\\w+");
    private final List<SemanticChunk> chunks = new ArrayList<>();

    @Override
    public void save(SemanticChunk chunk, float[] embedding) {
        chunks.add(chunk);
    }

    @Override
    public List<SemanticChunk> search(String query, int limit) {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isBlank()) {
            return chunks.stream()
                    .limit(limit)
                    .collect(Collectors.toList());
        }

        List<String> tokens = extractTokens(normalizedQuery);
        return chunks.stream()
                .sorted(Comparator.comparingInt(chunk -> score(chunk, normalizedQuery, tokens)).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private int score(SemanticChunk chunk, String normalizedQuery, List<String> tokens) {
        String content = normalize(chunk.getContent());
        String service = normalize(chunk.getService());
        List<String> metadataValues = chunk.getMetadata().values().stream()
                .map(this::normalize)
                .toList();

        int score = 0;
        if (content.contains(normalizedQuery)) {
            score += 30;
        }
        if (!tokens.isEmpty()) {
            int matchedTokens = 0;
            for (String token : tokens) {
                boolean matched = false;
                if (content.contains(token)) {
                    score += 5;
                    matched = true;
                }
                for (String metadataValue : metadataValues) {
                    if (metadataValue.contains(token)) {
                        score += 3;
                        matched = true;
                    }
                }
                if (!matched && service.contains(token)) {
                    score += 2;
                    matched = true;
                }
                if (matched) {
                    matchedTokens++;
                }
            }
            if (matchedTokens == tokens.size()) {
                score += 15;
            }
        }
        if (service.startsWith(tokens.get(0))) {
            score += 5;
        }
        return score;
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase().trim();
    }

    private List<String> extractTokens(String query) {
        var matcher = TOKEN_PATTERN.matcher(query);
        var tokens = new ArrayList<String>();
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }
}

