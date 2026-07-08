package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;

@Getter
@Builder
public class ConfigurationContext {

    private final String applicationName;
    private final String activeProfile;
    private final Map<String, String> values;
}

