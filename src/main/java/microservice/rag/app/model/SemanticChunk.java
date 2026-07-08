package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;
import microservice.rag.app.model.enums.ChunkType;

import java.util.Map;

@Getter
@Builder
public class SemanticChunk {

    private final String id;
    private final String service;
    private final ChunkType type;
    private final String content;
    private final Map<String, String> metadata;
}

