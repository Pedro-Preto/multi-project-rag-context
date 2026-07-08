package microservice.rag.app.service.discovery;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;

@Component
@Slf4j
public class DefaultServiceDetector implements ServiceDetector {

    private static final List<String> CONFIG_FILES = List.of(
            "application.yml",
            "application.yaml",
            "application.properties",
            "bootstrap.yml",
            "bootstrap.yaml"
    );

    @Override
    public boolean isMicroserviceRoot(Path path) {
        if (!Files.isDirectory(path)) {
            return false;
        }

        if (Files.exists(path.resolve("pom.xml"))
                || Files.exists(path.resolve("build.gradle"))
                || Files.exists(path.resolve("build.gradle.kts"))) {
            return true;
        }

        for (String configFile : CONFIG_FILES) {
            if (Files.exists(path.resolve("src/main/resources").resolve(configFile))) {
                return true;
            }
        }

        try (Stream<Path> stream = Files.walk(path.resolve("src/main/java"), 5, FileVisitOption.FOLLOW_LINKS)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(Path::toString)
                    .anyMatch(p -> p.contains("SpringBootApplication"));
        } catch (IOException e) {
            log.debug("Failed to scan for SpringBootApplication in {}", path, e);
            return false;
        }
    }
}

