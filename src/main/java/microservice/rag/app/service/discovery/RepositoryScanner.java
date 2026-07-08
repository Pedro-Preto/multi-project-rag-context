package microservice.rag.app.service.discovery;

import microservice.rag.app.model.MicroserviceProject;

import java.nio.file.Path;
import java.util.List;

public interface RepositoryScanner {

    List<MicroserviceProject> scan(Path rootFolder);
}

