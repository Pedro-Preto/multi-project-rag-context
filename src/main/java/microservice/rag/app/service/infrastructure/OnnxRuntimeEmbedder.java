package microservice.rag.app.service.infrastructure;

import ai.onnxruntime.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

@Component
public class OnnxRuntimeEmbedder implements OnnxEmbedder {

    @Value("${rag.embeder-path:c:/dev/embeder}")
    private String embederPath;

    private OrtEnvironment environment;
    private OrtSession session;
    private String inputName;

    @PostConstruct
    public void init() {
        try {
            environment = OrtEnvironment.getEnvironment();
            OrtSession.SessionOptions options = new OrtSession.SessionOptions();
            session = environment.createSession(embederPath, options);
            inputName = session.getInputNames().iterator().next();
        } catch (OrtException e) {
            throw new IllegalStateException("Unable to initialize ONNX embedder from path: " + embederPath, e);
        }
    }

    @Override
    public float[] embed(TokenizationResult tokenizationResult) {
        if (tokenizationResult == null || tokenizationResult.getTokenIds() == null || tokenizationResult.getTokenIds().length == 0) {
            return new float[0];
        }
        long[][] ids = new long[1][tokenizationResult.getTokenIds().length];
        ids[0] = tokenizationResult.getTokenIds();

        try (OnnxTensor inputTensor = OnnxTensor.createTensor(environment, ids)) {
            Map<String, OnnxTensor> inputs = new HashMap<>();
            inputs.put(inputName, inputTensor);
            try (OrtSession.Result result = session.run(inputs)) {
                if (result.isEmpty()) {
                    return new float[0];
                }
                Object output = result.get(0).getValue();
                if (output instanceof float[][] floatMatrix) {
                    return floatMatrix[0];
                }
                if (output instanceof float[] floatVector) {
                    return floatVector;
                }
                throw new IllegalStateException("Unexpected ONNX output type: " + output.getClass());
            }
        } catch (OrtException e) {
            throw new IllegalStateException("ONNX embedder failed to run", e);
        }
    }
}
