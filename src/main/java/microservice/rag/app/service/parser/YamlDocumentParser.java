package microservice.rag.app.service.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.enums.DocumentType;
import microservice.rag.app.model.ParsedDocument;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Slf4j
public class YamlDocumentParser implements DocumentParser {

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    @Override
    public boolean supports(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return name.endsWith(".yml") || name.endsWith(".yaml");
    }

    @Override
    public DocumentType supportedType() {
        return DocumentType.YAML;
    }

    @Override
    public ParsedDocument parse(Path file) {
        try {
            String content = Files.readString(file);
            Map<String, Object> tree = yamlMapper.readValue(content, LinkedHashMap.class);
            Map<String, String> metadata = new LinkedHashMap<>();
            flattenYaml(tree, "", metadata);
            return ParsedDocument.builder()
                    .path(file)
                    .type(DocumentType.YAML)
                    .content(content)
                    .metadata(metadata)
                    .build();
        } catch (IOException e) {
            log.error("Failed to parse YAML file {}", file, e);
            throw new IllegalStateException(e);
        }
    }

    private void flattenYaml(Map<String, Object> source, String prefix, Map<String, String> target) {
        source.forEach((key, value) -> {
            String nextKey = prefix.isEmpty() ? key : prefix + "." + key;
            if (value instanceof Map<?, ?> nested) {
                flattenYaml((Map<String, Object>) nested, nextKey, target);
            } else {
                target.put(nextKey, String.valueOf(value));
            }
        });
    }
}

