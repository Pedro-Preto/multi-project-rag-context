package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

import java.nio.file.Path;

@Getter
@Builder
public class MicroserviceProject {

    private final String name;
    private final Path rootPath;
}

