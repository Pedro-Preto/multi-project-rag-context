package microservice.rag.app.service.parser;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.enums.DocumentType;
import microservice.rag.app.model.ParsedDocument;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

@Component
@Slf4j
public class PropertiesDocumentParser implements DocumentParser {

    @Override
    public boolean supports(Path file) {
        return file.getFileName().toString().toLowerCase().endsWith(".properties");
    }

    @Override
    public DocumentType supportedType() {
        return DocumentType.PROPERTIES;
    }

    @Override
    public ParsedDocument parse(Path file) {
        Properties properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(file)) {
            properties.load(inputStream);
            Map<String, String> metadata = new LinkedHashMap<>();
            properties.forEach((key, value) -> metadata.put(String.valueOf(key), String.valueOf(value)));
            return ParsedDocument.builder()
                    .path(file)
                    .type(DocumentType.PROPERTIES)
                    .content(Files.readString(file))
                    .metadata(metadata)
                    .build();
        } catch (IOException e) {
            log.error("Failed to parse properties file {}", file, e);
            throw new IllegalStateException(e);
        }
    }
}

