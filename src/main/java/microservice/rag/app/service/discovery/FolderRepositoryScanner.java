package microservice.rag.app.service.discovery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.MicroserviceProject;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
@Slf4j
public class FolderRepositoryScanner implements RepositoryScanner {

    private final ServiceDetector serviceDetector;

    @Value("${rag.scan-depth:6}")
    private int scanDepth;

    @Override
    public List<MicroserviceProject> scan(Path rootFolder) {
        if (!Files.isDirectory(rootFolder)) {
            log.warn("Repository root does not exist or is not a directory: {}", rootFolder);
            return List.of();
        }

        try (Stream<Path> stream = Files.walk(rootFolder, scanDepth, FileVisitOption.FOLLOW_LINKS)) {
            List<Path> candidates = stream
                    .filter(Files::isDirectory)
                    .filter(serviceDetector::isMicroserviceRoot)
                    .collect(Collectors.toList());

            Set<Path> filtered = new HashSet<>();
            for (Path candidate : candidates) {
                boolean nested = candidates.stream()
                        .anyMatch(parent -> !parent.equals(candidate) && candidate.startsWith(parent));
                if (!nested) {
                    filtered.add(candidate);
                }
            }

            List<MicroserviceProject> projects = new ArrayList<>();
            for (Path projectRoot : filtered) {
                projects.add(MicroserviceProject.builder()
                        .name(projectRoot.getFileName().toString())
                        .rootPath(projectRoot)
                        .build());
            }

            log.info("Discovered {} microservice roots under {}", projects.size(), rootFolder);
            return projects;
        } catch (IOException e) {
            log.error("Failed to scan repository folder {}", rootFolder, e);
            return List.of();
        }
    }
}

