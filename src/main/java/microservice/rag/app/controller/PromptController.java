package microservice.rag.app.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import microservice.rag.app.model.LlmContext;
import microservice.rag.app.model.RetrievalContext;
import microservice.rag.app.service.context.ContextAssembler;
import microservice.rag.app.service.retrieval.HybridRetriever;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PromptController {

    private final HybridRetriever hybridRetriever;
    private final ContextAssembler contextAssembler;

    @Value("${rag.default-question:Summarize discovered services and dependencies.}")
    private String defaultQuestion;

    @GetMapping("/prompt")
    public LlmContext buildPrompt(@RequestParam(required = false) String question) {
        String effectiveQuestion = normalizeQuestion(question);
        RetrievalContext retrievalContext = hybridRetriever.retrieve(effectiveQuestion);
        return contextAssembler.build(effectiveQuestion, retrievalContext);
    }

    @GetMapping("/context")
    public RetrievalContext getContext(@RequestParam(required = false) String question) {
        String effectiveQuestion = normalizeQuestion(question);
        return hybridRetriever.retrieve(effectiveQuestion);
    }

    private String normalizeQuestion(String question) {
        return (question == null || question.isBlank())
                ? defaultQuestion
                : question.trim();
    }
}
