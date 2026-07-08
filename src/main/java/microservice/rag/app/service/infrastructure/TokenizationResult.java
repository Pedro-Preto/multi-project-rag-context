package microservice.rag.app.service.infrastructure;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class TokenizationResult {

    private final List<String> tokens;
    private final long[] tokenIds;
}
