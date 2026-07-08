package microservice.rag.app.service.parser;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ParserRegistry {

    private final List<DocumentParser> parsers;

    public DocumentParser resolve(Path file) {
        return parsers.stream()
                .filter(parser -> parser.supports(file))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No parser available for " + file));
    }
}

