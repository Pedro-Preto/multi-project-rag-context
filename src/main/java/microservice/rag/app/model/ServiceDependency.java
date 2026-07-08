package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;
import microservice.rag.app.model.enums.DependencyType;

@Getter
@Builder
public class ServiceDependency {

    private final String sourceService;
    private final String targetService;
    private final DependencyType type;
}

