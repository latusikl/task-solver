package pl.latusikl.tasksolver.logging;

import java.util.UUID;

import org.springframework.http.ResponseEntity;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.multimodal.dto.ImgAnalysisResultDto;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.dto.UserInput;

public interface AuditLogger
{
	void imgAnalyzed(UUID sessionId, ImgAnalysisResultDto analysisResult);

	void agentLoaded(AgentEntity agent, boolean isNew);

	void messageReceived(UserInput inputMessage);

	void sessionCreated(String sessionId, String orchestratorAgentId, String agentName);

	void printApiResponse(ResponseEntity<?> response, String sessionId);

	void printApiResponse(ResponseEntity<?> response, UUID sessionId);

	void printApiResponse(ResponseEntity<?> response, UUID sessionId, UUID instanceId);

	void printToolCall(String toolName, String toolId, String arguments, ToolCallContext sessionData);

	void printToolResponse(ToolCallContext sessionData, ToolCallResponse toolCallResponse);

	void printToolResponse(String id, ToolResponse statusToolResponse, String sessionId);

	void agentInstanceCreated(AgentInstanceEntity savedInstance);

	void agentInstanceStarted(AgentInstanceEntity instance);

	void printAgentResponse(AgentInstanceOutput response);

	void speechTranscribe(UUID sessionId, String result);

	void textToSpeechCalled(String text, UUID sessionId);
}
