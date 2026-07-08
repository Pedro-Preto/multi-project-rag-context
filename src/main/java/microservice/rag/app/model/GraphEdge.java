package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GraphEdge {

    private final String source;
    private final String target;
    private final String relation;
}

