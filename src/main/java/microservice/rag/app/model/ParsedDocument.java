package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;
import microservice.rag.app.model.enums.DocumentType;

import java.nio.file.Path;
import java.util.Map;

@Getter
@Builder
public class ParsedDocument {

    private final Path path;
    private final DocumentType type;
    private final String content;
    private final Map<String, String> metadata;
}

