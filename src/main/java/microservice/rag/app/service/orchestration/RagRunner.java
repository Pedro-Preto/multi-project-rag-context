package microservice.rag.app.service.orchestration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagRunner implements CommandLineRunner {

    private final RagOrchestrator orchestrator;

    @Value("${rag.root-folder:./}")
    private String rootFolder;

    @Value("${rag.default-question:Summarize discovered services and dependencies.}")
    private String defaultQuestion;

    @Override
    public void run(String... args) {
        Path rootPath = Path.of(rootFolder).toAbsolutePath();
        orchestrator.initialize(rootPath);
        String prompt = orchestrator.buildPrompt(defaultQuestion);
        log.info("Generated prompt for LLM:\n{}", prompt);
    }
}

