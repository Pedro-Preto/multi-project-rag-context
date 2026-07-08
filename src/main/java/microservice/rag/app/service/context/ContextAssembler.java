package microservice.rag.app.service.context;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.GraphEdge;
import microservice.rag.app.model.GraphNode;
import microservice.rag.app.model.LlmContext;
import microservice.rag.app.model.RetrievalContext;
import microservice.rag.app.model.SemanticChunk;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ContextAssembler {

    public LlmContext build(String query, RetrievalContext retrievalContext) {
        String chunksSummary = retrievalContext.getChunks().stream()
                .map(chunk -> "- [" + chunk.getType() + "] " + chunk.getService() + ": " + summarize(chunk.getContent()))
                .collect(Collectors.joining("\n"));

        String nodesSummary = retrievalContext.getNodes().stream()
                .map(node -> "- " + node.getType() + ": " + node.getId())
                .collect(Collectors.joining("\n"));

        String edgesSummary = retrievalContext.getNodes().stream()
                .flatMap(node -> node.getAttributes().entrySet().stream())
                .map(entry -> "- " + entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("\n"));

        String prompt = "Context for question: " + query + "\n\n" +
                "Relevant nodes:\n" + nodesSummary + "\n\n" +
                "Relevant chunks:\n" + chunksSummary + "\n\n" +
                "Attributes:\n" + edgesSummary;

        return LlmContext.builder()
                .query(query)
                .prompt(prompt)
                .chunks(retrievalContext.getChunks())
                .graphNodes(retrievalContext.getNodes())
                .graphEdges(retrievalContext.getNodes().stream()
                        .flatMap(node -> node.getAttributes().entrySet().stream()
                                .map(entry -> GraphEdge.builder()
                                        .source(node.getId())
                                        .target(entry.getKey())
                                        .relation(entry.getValue())
                                        .build()))
                        .collect(Collectors.toList()))
                .build();
    }

    private String summarize(String content) {
        if (content.length() <= 120) {
            return content.replaceAll("\\s+", " ").trim();
        }
        return content.substring(0, 116).replaceAll("\\s+", " ").trim() + "...";
    }
}

