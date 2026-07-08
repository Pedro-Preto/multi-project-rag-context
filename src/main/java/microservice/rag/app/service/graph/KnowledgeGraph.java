package microservice.rag.app.service.graph;

import microservice.rag.app.model.GraphEdge;
import microservice.rag.app.model.GraphNode;

import java.util.List;

public interface KnowledgeGraph {

    void addNode(GraphNode node);

    void addEdge(GraphEdge edge);

    List<GraphNode> allNodes();

    List<GraphEdge> allEdges();

    List<GraphNode> neighbours(String nodeId);

    List<GraphNode> neighbours(String nodeId, String relation);
}

