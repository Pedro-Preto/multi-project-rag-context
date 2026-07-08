package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;
import microservice.rag.app.model.enums.NodeType;

import java.util.Map;

@Getter
@Builder
public class GraphNode {

    private final String id;
    private final NodeType type;
    private final Map<String, String> attributes;
}

