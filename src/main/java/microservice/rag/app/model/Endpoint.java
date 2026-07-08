package microservice.rag.app.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Endpoint {

    private final String serviceName;
    private final String path;
    private final String method;
    private final String controller;
    private final String requestType;
    private final String responseType;
}

