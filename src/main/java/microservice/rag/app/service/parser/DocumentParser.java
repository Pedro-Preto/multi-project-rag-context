package microservice.rag.app.service.parser;

import microservice.rag.app.model.enums.DocumentType;
import microservice.rag.app.model.ParsedDocument;

import java.nio.file.Path;

public interface DocumentParser {

    boolean supports(Path file);

    DocumentType supportedType();

    ParsedDocument parse(Path file);
}

