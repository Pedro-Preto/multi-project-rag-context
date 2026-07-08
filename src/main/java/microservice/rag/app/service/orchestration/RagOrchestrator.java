package microservice.rag.app.service.orchestration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import microservice.rag.app.service.analysis.ConfigurationResolver;
import microservice.rag.app.service.analysis.JavaSourceAnalyzer;
import microservice.rag.app.service.discovery.RepositoryScanner;
import microservice.rag.app.service.graph.KnowledgeGraphBuilder;
import microservice.rag.app.service.infrastructure.EmbeddingProvider;
import microservice.rag.app.service.infrastructure.VectorRepository;
import microservice.rag.app.model.AnalysisResult;
import microservice.rag.app.model.ConfigurationContext;
import microservice.rag.app.model.enums.DocumentType;
import microservice.rag.app.model.enums.ChunkType;
import microservice.rag.app.model.MicroserviceProject;
import microservice.rag.app.model.ParsedDocument;
import microservice.rag.app.model.RetrievalContext;
import microservice.rag.app.model.SemanticChunk;
import microservice.rag.app.service.parser.ParserRegistry;
import microservice.rag.app.service.retrieval.HybridRetriever;
import microservice.rag.app.service.context.ContextAssembler;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagOrchestrator {

    private final RepositoryScanner repositoryScanner;
    private final ParserRegistry parserRegistry;
    private final ConfigurationResolver configurationResolver;
    private final JavaSourceAnalyzer javaSourceAnalyzer;
    private final KnowledgeGraphBuilder graphBuilder;
    private final EmbeddingProvider embeddingProvider;
    private final VectorRepository vectorRepository;
    private final HybridRetriever hybridRetriever;
    private final ContextAssembler contextAssembler;

    @Value("${rag.default-question:Summarize discovered services and dependencies.}")
    private String defaultQuestion;

    public void initialize(Path rootFolder) {
        log.info("Starting RAG initialization for {}", rootFolder);
        List<MicroserviceProject> projects = repositoryScanner.scan(rootFolder);
        projects.forEach(this::processProject);
        log.info("RAG initialization complete with {} projects indexed", projects.size());
    }

    public String buildPrompt(String question) {
        if (question == null || question.isBlank()) {
            question = defaultQuestion;
        }
        RetrievalContext retrievalContext = hybridRetriever.retrieve(question);
        return contextAssembler.build(question, retrievalContext).getPrompt();
    }

    private void processProject(MicroserviceProject project) {
        List<ParsedDocument> documents = loadDocuments(project.getRootPath());
        ConfigurationContext configuration = configurationResolver.resolve(documents);
        Map<String, String> properties = configuration.getValues();
        AnalysisResult analysis = javaSourceAnalyzer.analyze(project, properties);

        analysis = AnalysisResult.builder()
                .serviceName(analysis.getServiceName())
                .endpoints(analysis.getEndpoints())
                .dependencies(analysis.getDependencies())
                .kafkaTopics(analysis.getKafkaTopics())
                .producedKafkaTopics(analysis.getProducedKafkaTopics())
                .consumedKafkaTopics(analysis.getConsumedKafkaTopics())
                .configuration(configuration)
                .properties(properties)
                .build();

        graphBuilder.addServiceAnalysis(analysis);
        publishChunks(project, analysis, documents);
    }

    private List<ParsedDocument> loadDocuments(Path projectRoot) {
        if (!Files.exists(projectRoot)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.walk(projectRoot, FileVisitOption.FOLLOW_LINKS)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> !path.getFileName().toString().startsWith("."))
                    .filter(this::isSupportedDocument)
                    .map(this::parseDocument)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("Failed to collect configuration documents for {}", projectRoot, e);
            return Collections.emptyList();
        }
    }

    private boolean isSupportedDocument(Path path) {
        try {
            return parserRegistry.resolve(path) != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private ParsedDocument parseDocument(Path path) {
        try {
            return parserRegistry.resolve(path).parse(path);
        } catch (Exception e) {
            log.warn("Skipping unsupported or invalid document {}", path, e);
            return null;
        }
    }

    private void publishChunks(MicroserviceProject project,
                               AnalysisResult analysis,
                               List<ParsedDocument> documents) {
        List<SemanticChunk> chunks = new ArrayList<>();

        chunks.add(SemanticChunk.builder()
                .id(project.getName() + ":summary")
                .service(project.getName())
                .type(ChunkType.SERVICE_SUMMARY)
                .content(buildServiceSummary(analysis))
                .metadata(Map.of("service", project.getName()))
                .build());

        documents.stream()
                .filter(doc -> doc.getType() == DocumentType.YAML || doc.getType() == DocumentType.PROPERTIES)
                .forEach(doc -> chunks.add(SemanticChunk.builder()
                        .id(project.getName() + ":config:" + project.getRootPath().relativize(doc.getPath()))
                        .service(project.getName())
                        .type(ChunkType.CONFIGURATION)
                        .content(doc.getContent())
                        .metadata(Map.of("path", project.getRootPath().relativize(doc.getPath()).toString()))
                        .build()));

        analysis.getEndpoints().forEach(endpoint -> chunks.add(SemanticChunk.builder()
                .id(project.getName() + ":endpoint:" + endpoint.getMethod() + ":" + endpoint.getPath())
                .service(project.getName())
                .type(ChunkType.CONTROLLER)
                .content("Endpoint " + endpoint.getMethod() + " " + endpoint.getPath() + " in " + endpoint.getController())
                .metadata(Map.of("path", endpoint.getPath(), "method", endpoint.getMethod()))
                .build()));

        chunks.forEach(chunk -> vectorRepository.save(chunk, embeddingProvider.embed(chunk.getContent())));
    }

    private String buildServiceSummary(AnalysisResult analysis) {
        String endpoints = analysis.getEndpoints().stream()
                .map(endpoint -> endpoint.getMethod() + " " + endpoint.getPath())
                .collect(Collectors.joining(", "));
        String dependencies = analysis.getDependencies().stream()
                .map(dep -> dep.getType() + "->" + dep.getTargetService())
                .collect(Collectors.joining(", "));
        String topics = String.join(", ", analysis.getKafkaTopics());

        return "Service " + analysis.getServiceName() + " publishes topics [" + topics + "] and exposes endpoints [" + endpoints + "] with dependencies [" + dependencies + "]";
    }
}

