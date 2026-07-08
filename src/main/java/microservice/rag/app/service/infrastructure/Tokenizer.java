package microservice.rag.app.service.infrastructure;

public interface Tokenizer {

    TokenizationResult tokenize(String text);

}
