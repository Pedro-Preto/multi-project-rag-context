package microservice.rag.app.service.analysis;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.body.VariableDeclarator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import microservice.rag.app.model.AnalysisResult;
import microservice.rag.app.model.enums.DependencyType;
import microservice.rag.app.model.Endpoint;
import microservice.rag.app.model.MicroserviceProject;
import microservice.rag.app.model.ServiceDependency;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@Slf4j
public class JavaSourceAnalyzer {

    public AnalysisResult analyze(MicroserviceProject project, Map<String, String> properties) {
        Path sourceRoot = project.getRootPath().resolve("src/main/java");
        List<Endpoint> endpoints = new ArrayList<>();
        List<ServiceDependency> dependencies = new ArrayList<>();
        Set<String> kafkaTopics = new HashSet<>();
        Set<String> producedTopics = new HashSet<>();
        Set<String> consumedTopics = new HashSet<>();

        if (Files.exists(sourceRoot)) {
            try (Stream<Path> stream = Files.walk(sourceRoot, FileVisitOption.FOLLOW_LINKS)) {
                List<Path> javaFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(path -> path.toString().endsWith(".java"))
                        .collect(Collectors.toList());

                for (Path javaFile : javaFiles) {
                    try {
                        CompilationUnit unit = StaticJavaParser.parse(javaFile);
                        for (ClassOrInterfaceDeclaration type : unit.findAll(ClassOrInterfaceDeclaration.class)) {
                            String className = type.getNameAsString();
                            boolean isController = hasAnyAnnotation(type, "RestController", "Controller");
                            String classRequestPath = resolveRequestMapping(type).orElse("");

                            if (isController) {
                                for (MethodDeclaration method : type.getMethods()) {
                                    String methodPath = detectMethodPath(method);
                                    if (methodPath == null) {
                                        continue;
                                    }
                                    String fullPath = joinPaths(classRequestPath, methodPath);
                                    endpoints.add(Endpoint.builder()
                                            .serviceName(project.getName())
                                            .path(fullPath)
                                            .method(resolveHttpMethod(method))
                                            .controller(className)
                                            .requestType(resolveRequestType(method))
                                            .responseType(method.getType().asString())
                                            .build());
                                }
                            }

                            if (hasAnyAnnotation(type, "FeignClient")) {
                                resolveFeignClient(type).ifPresent(target -> dependencies.add(ServiceDependency.builder()
                                        .sourceService(project.getName())
                                        .targetService(target)
                                        .type(DependencyType.FEIGN)
                                        .build()));
                            }

                            Map<String, String> fieldTopics = resolveFieldTopics(type, properties);

                            if (hasAnyAnnotation(type, "KafkaListener")) {
                                resolveKafkaTopics(type, fieldTopics, properties).forEach(topic -> {
                                    kafkaTopics.add(topic);
                                    consumedTopics.add(topic);
                                });
                            }

                            type.getMethods().stream()
                                    .flatMap(method -> resolveProducerTopics(method, fieldTopics, properties).stream())
                                    .forEach(topic -> {
                                        kafkaTopics.add(topic);
                                        producedTopics.add(topic);
                                    });
                        }

                        unit.findAll(MethodDeclaration.class).stream()
                                .filter(method -> hasAnyAnnotation(method, "KafkaListener"))
                                .forEach(method -> {
                                    ClassOrInterfaceDeclaration parentType = method.findAncestor(ClassOrInterfaceDeclaration.class).orElse(null);
                                    Map<String, String> fieldTopics = parentType != null ? resolveFieldTopics(parentType, properties) : Map.of();
                                    resolveKafkaTopics(method, fieldTopics, properties).forEach(topic -> {
                                        kafkaTopics.add(topic);
                                        consumedTopics.add(topic);
                                    });
                                });
                    } catch (IOException e) {
                        log.warn("Unable to parse Java file {}", javaFile, e);
                    }
                }
            } catch (IOException e) {
                log.error("Java source analysis failed for {}", project.getRootPath(), e);
            }
        }

        return AnalysisResult.builder()
                .serviceName(project.getName())
                .endpoints(endpoints)
                .dependencies(dependencies)
                .kafkaTopics(kafkaTopics)
                .producedKafkaTopics(producedTopics)
                .consumedKafkaTopics(consumedTopics)
                .configuration(null)
                .properties(properties)
                .build();
    }

    private boolean hasAnyAnnotation(com.github.javaparser.ast.nodeTypes.NodeWithAnnotations<?> node, String... names) {
        for (AnnotationExpr annotation : node.getAnnotations()) {
            for (String name : names) {
                if (annotation.getNameAsString().equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private java.util.Optional<String> resolveRequestMapping(ClassOrInterfaceDeclaration type) {
        return type.getAnnotationByName("RequestMapping")
                .flatMap(this::extractValueAttribute);
    }

    private String detectMethodPath(MethodDeclaration method) {
        for (String annotation : List.of("GetMapping", "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping", "RequestMapping")) {
            if (hasAnyAnnotation(method, annotation)) {
                return method.getAnnotationByName(annotation)
                        .flatMap(this::extractValueAttribute)
                        .orElse("/");
            }
        }
        return null;
    }

    private String resolveHttpMethod(MethodDeclaration method) {
        if (hasAnyAnnotation(method, "GetMapping")) {
            return "GET";
        }
        if (hasAnyAnnotation(method, "PostMapping")) {
            return "POST";
        }
        if (hasAnyAnnotation(method, "PutMapping")) {
            return "PUT";
        }
        if (hasAnyAnnotation(method, "DeleteMapping")) {
            return "DELETE";
        }
        if (hasAnyAnnotation(method, "PatchMapping")) {
            return "PATCH";
        }
        return "REQUEST";
    }

    private java.util.Optional<String> extractValueAttribute(AnnotationExpr annotation) {
        if (annotation.isSingleMemberAnnotationExpr()) {
            Expression memberValue = annotation.asSingleMemberAnnotationExpr().getMemberValue();
            if (memberValue.isStringLiteralExpr()) {
                return java.util.Optional.of(memberValue.asStringLiteralExpr().asString());
            }
        }
        if (annotation.isNormalAnnotationExpr()) {
            for (MemberValuePair pair : annotation.asNormalAnnotationExpr().getPairs()) {
                if (pair.getNameAsString().equals("value") || pair.getNameAsString().equals("path")) {
                    Expression value = pair.getValue();
                    if (value.isStringLiteralExpr()) {
                        return java.util.Optional.of(value.asStringLiteralExpr().asString());
                    }
                }
            }
        }
        return java.util.Optional.empty();
    }

    private java.util.Optional<String> resolveFeignClient(ClassOrInterfaceDeclaration type) {
        return type.getAnnotationByName("FeignClient")
                .flatMap(this::extractValueAttribute)
                .or(() -> type.getAnnotationByName("FeignClient")
                        .flatMap(annotation -> annotation.isNormalAnnotationExpr()
                                ? annotation.asNormalAnnotationExpr().getPairs().stream()
                                        .filter(pair -> pair.getNameAsString().equals("name") || pair.getNameAsString().equals("value"))
                                        .findFirst()
                                        .flatMap(pair -> extractStringValue(pair.getValue()))
                                : java.util.Optional.empty()));
    }

    private Map<String, String> resolveFieldTopics(ClassOrInterfaceDeclaration type, Map<String, String> properties) {
        Map<String, String> fieldTopics = new HashMap<>();
        for (FieldDeclaration field : type.getFields()) {
            for (VariableDeclarator variable : field.getVariables()) {
                variable.getAnnotationByName("Value")
                        .flatMap(this::extractValueAttribute)
                        .flatMap(value -> resolveValueExpression(value, properties))
                        .ifPresent(resolved -> fieldTopics.put(variable.getNameAsString(), resolved));

                if (!fieldTopics.containsKey(variable.getNameAsString()) && variable.getInitializer().isPresent()) {
                    Expression initializer = variable.getInitializer().get();
                    extractStringValue(initializer).ifPresent(resolved -> fieldTopics.put(variable.getNameAsString(), resolved));
                }
            }
        }
        return fieldTopics;
    }

    private java.util.Optional<String> resolveValueExpression(String rawValue, Map<String, String> properties) {
        if (rawValue.startsWith("${") && rawValue.endsWith("}")) {
            String placeholder = rawValue.substring(2, rawValue.length() - 1);
            String defaultValue = null;
            int colonIndex = placeholder.indexOf(':');
            if (colonIndex >= 0) {
                defaultValue = placeholder.substring(colonIndex + 1);
                placeholder = placeholder.substring(0, colonIndex);
            }
            return java.util.Optional.ofNullable(properties.getOrDefault(placeholder, defaultValue));
        }
        return java.util.Optional.of(rawValue);
    }

    private Set<String> resolveProducerTopics(MethodDeclaration method, Map<String, String> fieldTopics, Map<String, String> properties) {
        return method.findAll(MethodCallExpr.class).stream()
                .filter(call -> call.getNameAsString().equals("send"))
                .flatMap(call -> extractTopicValues(call.getArguments().isEmpty() ? null : call.getArgument(0), fieldTopics, properties)
                        .stream())
                .collect(Collectors.toSet());
    }

    private Set<String> resolveKafkaTopics(com.github.javaparser.ast.nodeTypes.NodeWithAnnotations<?> node, Map<String, String> fieldTopics, Map<String, String> properties) {
        return node.getAnnotationByName("KafkaListener")
                .flatMap(annotation -> {
                    if (annotation.isNormalAnnotationExpr()) {
                        return annotation.asNormalAnnotationExpr().getPairs().stream()
                                .filter(pair -> pair.getNameAsString().equals("topics") || pair.getNameAsString().equals("topic"))
                                .findFirst()
                                .flatMap(pair -> extractTopicValues(pair.getValue(), fieldTopics, properties));
                    }
                    return java.util.Optional.empty();
                })
                .orElse(Set.of());
    }

    private java.util.Optional<String> extractStringValue(Expression expression) {
        if (expression.isStringLiteralExpr()) {
            return java.util.Optional.of(expression.asStringLiteralExpr().asString());
        }
        return java.util.Optional.empty();
    }

    private java.util.Optional<Set<String>> extractTopicValues(Expression expression, Map<String, String> fieldTopics, Map<String, String> properties) {
        if (expression == null) {
            return java.util.Optional.empty();
        }
        if (expression.isStringLiteralExpr()) {
            return java.util.Optional.of(Set.of(resolveValueExpression(expression.asStringLiteralExpr().asString(), properties)
                    .orElse(expression.asStringLiteralExpr().asString())));
        }
        if (expression.isArrayInitializerExpr()) {
            Set<String> topics = expression.asArrayInitializerExpr().getValues().stream()
                    .flatMap(valueExpr -> extractTopicValues(valueExpr, fieldTopics, properties).stream())
                    .flatMap(Set::stream)
                    .collect(Collectors.toSet());
            return java.util.Optional.of(topics);
        }
        if (expression.isNameExpr()) {
            return java.util.Optional.ofNullable(fieldTopics.get(expression.asNameExpr().getNameAsString()))
                    .map(Set::of);
        }
        if (expression.isFieldAccessExpr()) {
            return java.util.Optional.ofNullable(fieldTopics.get(expression.asFieldAccessExpr().getNameAsString()))
                    .map(Set::of);
        }
        if (expression.isObjectCreationExpr()) {
            ObjectCreationExpr creation = expression.asObjectCreationExpr();
            if (!creation.getArguments().isEmpty()) {
                return extractTopicValues(creation.getArgument(0), fieldTopics, properties);
            }
        }
        return java.util.Optional.empty();
    }

    private String resolveRequestType(MethodDeclaration method) {
        if (!method.getParameters().isEmpty()) {
            return method.getParameter(0).getType().asString();
        }
        return "void";
    }

    private String joinPaths(String base, String child) {
        if (base == null || base.isBlank() || base.equals("/")) {
            return child.startsWith("/") ? child : "/" + child;
        }
        if (child == null || child.isBlank() || child.equals("/")) {
            return base;
        }
        return (base.endsWith("/") ? base.substring(0, base.length() - 1) : base)
                + (child.startsWith("/") ? child : "/" + child);
    }
}

