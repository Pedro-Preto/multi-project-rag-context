package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Getter
@Builder
public class AnalysisResult {

    private final String serviceName;
    private final List<Endpoint> endpoints;
    private final List<ServiceDependency> dependencies;
    private final Set<String> kafkaTopics;
    private final Set<String> producedKafkaTopics;
    private final Set<String> consumedKafkaTopics;
    private final ConfigurationContext configuration;
    private final Map<String, String> properties;
}

