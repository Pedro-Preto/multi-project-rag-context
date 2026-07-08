package microservice.rag.app.service.discovery;

import java.nio.file.Path;

public interface ServiceDetector {

    boolean isMicroserviceRoot(Path path);
}

