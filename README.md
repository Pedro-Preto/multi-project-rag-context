# Spring Boot RAG Microservice Analyzer

This project is a Spring Boot application that analyzes Java microservice source code, builds a runtime knowledge graph, and exposes retrieval endpoints for prompt/context generation.

## Key features

- Java source analysis with JavaParser
- Runtime in-memory knowledge graph for services, endpoints, dependencies, and Kafka topics
- Kafka topic production and consumption detection
- Prompt/context retrieval API for RAG-style workflows
- YAML-based application configuration

## Project structure

- `src/main/java/microservice/rag/app/controller`
  - `PromptController.java` — provides HTTP endpoints for prompt and context retrieval
- `src/main/java/microservice/rag/app/service/analysis`
  - source analysis and Kafka topic extraction
- `src/main/java/microservice/rag/app/service/graph`
  - in-memory graph storage and search
- `src/main/java/microservice/rag/app/service/orchestration`
  - initialization and project processing
- `src/main/java/microservice/rag/app/service/retrieval`
  - hybrid retrieval combining graph and semantic chunks
- `src/main/java/microservice/rag/app/model`
  - domain objects for analysis results, graph nodes, and context

## API Endpoints

### `GET /api/v1/prompt`
Builds a complete prompt from the retrieved context.

Query parameters:
- `question` (optional)

Response:
- `query`
- `prompt`
- `chunks`
- `graphNodes`
- `graphEdges`

### `GET /api/v1/context`
Returns raw retrieval data without building the prompt.

Query parameters:
- `question` (optional)

Response:
- `chunks`
- `graphNodes`

If `question` is omitted or blank, the default fallback is:
`Summarize discovered services and dependencies.`

## Running the application

Use the Maven wrapper from the project root:

```powershell
./mvnw.cmd spring-boot:run
```

Then call the API at `http://localhost:8080/api/v1/prompt` or `http://localhost:8080/api/v1/context`.

## Swagger UI

Once the app is running, open:

- `http://localhost:8080/swagger-ui/index.html`

## Local tokenizer and ONNX embeder

This project is prepared to use a real Hugging Face tokenizer and a real ONNX runtime-based embedder.
Configure the artifacts in `src/main/resources/application.yml` under the `rag` section:

- `tokenizer-path`: path to the Hugging Face tokenizer artifacts (default `c:/dev/tokenizer`)
- `embeder-path`: path to the ONNX embedding model file (default `c:/dev/embeder`)

These defaults are placeholders; replace them with your actual local paths when running.

### Required dependencies

Make sure your `pom.xml` includes the tokenizer and ONNX runtime dependencies:

```xml
<dependency>
  <groupId>ai.djl</groupId>
  <artifactId>tokenizers</artifactId>
  <version>0.28.0</version>
</dependency>

<dependency>
  <groupId>com.microsoft.onnxruntime</groupId>
  <artifactId>onnxruntime</artifactId>
  <version>1.15.0</version>
</dependency>
```

The project now uses `HuggingFaceTokenizer` and `OnnxRuntimeEmbedder` directly, with no mock fallback.

This provides interactive documentation for the prompt/context API endpoints.

## Notes

- The graph is runtime-only and stored in-memory.
- No external database is required.
- The prompt endpoint assembles a single text prompt from retrieved graph and chunk context, while the context endpoint returns the raw retrieval results.
