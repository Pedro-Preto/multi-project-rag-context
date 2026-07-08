package microservice.rag.app.service.analysis;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.ConfigurationContext;
import microservice.rag.app.model.enums.DocumentType;
import microservice.rag.app.model.ParsedDocument;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class SpringConfigurationResolver implements ConfigurationResolver {

    @Override
    public ConfigurationContext resolve(List<ParsedDocument> documents) {
        Map<String, String> values = new LinkedHashMap<>();

        for (ParsedDocument document : documents) {
            if (document.getType() == DocumentType.YAML || document.getType() == DocumentType.PROPERTIES) {
                values.putAll(document.getMetadata());
            }
        }

        return ConfigurationContext.builder()
                .applicationName(values.getOrDefault("spring.application.name", values.get("application.name")))
                .activeProfile(values.get("spring.profiles.active"))
                .values(Map.copyOf(values))
                .build();
    }
}

