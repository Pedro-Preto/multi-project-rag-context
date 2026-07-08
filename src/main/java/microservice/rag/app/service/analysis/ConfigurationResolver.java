package microservice.rag.app.service.analysis;

import microservice.rag.app.model.ConfigurationContext;
import microservice.rag.app.model.ParsedDocument;

import java.util.List;

public interface ConfigurationResolver {

    ConfigurationContext resolve(List<ParsedDocument> documents);
}

