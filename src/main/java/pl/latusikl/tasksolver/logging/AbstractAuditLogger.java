package pl.latusikl.tasksolver.logging;

import java.util.UUID;

import org.jspecify.annotations.NonNull;
import org.springframework.http.ResponseEntity;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.multimodal.dto.ImgAnalysisResultDto;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.dto.UserInput;

public abstract class AbstractAuditLogger implements AuditLogger
{
	private static final String API_RESPONSE = "API RESPONSE";
	private static final String STATUS_CODE = "Status Code";
	private static final String RESPONSE_BODY = "Response Body";

	protected abstract AuditMsg buildMessage();

	protected abstract void emit(String formattedMessage);

	@Override
	public void imgAnalyzed(final UUID sessionId, final ImgAnalysisResultDto analysisResult)
	{
		final AuditMsg msg = buildMessage();

		msg.title("IMAGE ANALYZED")
		   .threadParam()
		   .sessionParam(sessionId)
		   .detailsParamLine("Summary", String.join(", ", analysisResult.summary()))
		   .detailsParamLine("Description", analysisResult.description())
		   .end();

		emit(msg.end());
	}

	@Override
	public void agentLoaded(final AgentEntity agent, final boolean isNew)
	{
		final AuditMsg msg = buildMessage();

		final String msgContent = msg.title("AGENT " + (isNew ? "LOADED" : "UPDATED"))
		                             .threadParam()
		                             .agentParam(agent.getName())
		                             .paramLine("Model", agent.getAiModel())
		                             .paramLine("Tools", agent.getToolNames())
		                             .end();
		emit(msgContent);
	}

	@Override
	public void messageReceived(final UserInput inputMessage)
	{
		final AuditMsg msg = buildMessage();

		final String msgContent = msg.title("MESSAGE RECEIVED")
		                             .threadParam()
		                             .sessionParam(inputMessage.sessionID())
		                             .detailsParamLine("Message", inputMessage.msg())
		                             .end();
		emit(msgContent);
	}

	@Override
	public void sessionCreated(final String sessionId, final String orchestratorAgentId, final String agentName)
	{
		final AuditMsg msg = buildMessage();

		final String msgContent = msg.title("NEW SESSION CREATED")
		                             .sessionParam(sessionId)
		                             .paramLine("Orchestrating Agent ID", orchestratorAgentId)
		                             .paramLine("Agent Template", agentName)
		                             .end();
		emit(msgContent);
	}

	@Override
	public void printApiResponse(final ResponseEntity<?> response, final String sessionId)
	{
		final String statusLine = getStatusValue(response);
		final AuditMsg msg = buildMessage();

		msg.title(API_RESPONSE)
		   .threadParam()
		   .sessionParam(sessionId)
		   .paramLine(STATUS_CODE, getStatusCodeValue(response))
		   .line(statusLine)
		   .sectionBreak()
		   .detailsParamLine(RESPONSE_BODY, response.getBody());

		emit(msg.end());
	}

	@Override
	public void printApiResponse(final ResponseEntity<?> response, final UUID sessionId)
	{
		final String statusLine = getStatusValue(response);
		final AuditMsg msg = buildMessage();

		msg.title(API_RESPONSE)
		   .threadParam()
		   .sessionParam(sessionId)
		   .paramLine(STATUS_CODE, getStatusCodeValue(response))
		   .line(statusLine)
		   .sectionBreak()
		   .detailsParamLine(RESPONSE_BODY, response.getBody());

		emit(msg.end());
	}

	@Override
	public void printApiResponse(final ResponseEntity<?> response, final UUID sessionId, final UUID instanceId)
	{
		final String statusLine = getStatusValue(response);
		final AuditMsg msg = buildMessage();

		msg.title(API_RESPONSE)
		   .threadParam()
		   .sessionParam(sessionId)
		   .agentInstanceParam(instanceId)
		   .paramLine(STATUS_CODE, getStatusCodeValue(response))
		   .line(statusLine)
		   .sectionBreak()
		   .detailsParamLine(RESPONSE_BODY, response.getBody());

		emit(msg.end());
	}

	@Override
	public void printToolCall(final String toolName, final String toolId, final String arguments,
	                          final ToolCallContext sessionData)
	{
		final AuditMsg msg = buildMessage();

		AuditMsg builder = msg.title("TOOL CALL: " + toolName)
		                      .threadParam();

		if (sessionData != null && sessionData.sessionId() != null)
		{
			builder = builder.sessionParam(sessionData.sessionId().toString());
		}

		builder.sectionBreak()
		       .detailsParamLine("Arguments", arguments)
		       .statusLine("⏳ EXECUTING...");

		emit(builder.end());
	}

	@Override
	public void printToolResponse(final ToolCallContext sessionData, final ToolCallResponse toolCallResponse)
	{
		final String sessionId = sessionData != null && sessionData.sessionId() != null
				? sessionData.sessionId().toString()
				: null;
		printToolResponse(toolCallResponse.callId(), toolCallResponse.response(), sessionId);
	}

	@Override
	public void printToolResponse(final String id, final ToolResponse statusToolResponse, final String sessionId)
	{
		final AuditMsg msg = buildMessage();

		msg.title("TOOL RESPONSE [" + id + "]")
		   .threadParam()
		   .paramLine("Tool Call ID", id)
		   .sessionParam(sessionId);

		if (statusToolResponse.error() != null)
		{
			msg.statusLine("❌ ERROR")
			   .sectionBreak()
			   .paramLine("Error: ", statusToolResponse.error());
		}
		else
		{
			msg.statusLine("✓ SUCCESS")
			   .sectionBreak()
			   .paramLine("Message", statusToolResponse.message())
			   .detailsParamLine("Data", statusToolResponse.data());
		}

		emit(msg.end());
	}

	@Override
	public void agentInstanceCreated(final AgentInstanceEntity savedInstance)
	{
		final AuditMsg msg = buildMessage();

		final String msgContent = msg.title("AGENT INSTANCE CREATED")
		                             .sessionParam(savedInstance.getSessionId())
		                             .paramLine("Instance ID", savedInstance.getId())
		                             .paramLine("Agent: ", savedInstance.getAgentId())
		                             .end();
		emit(msgContent);
	}

	@Override
	public void agentInstanceStarted(final AgentInstanceEntity instance)
	{
		final AuditMsg msg = buildMessage();

		final String msgContent = msg.title("AGENT INSTANCE STARTED")
		                             .sessionParam(instance.getSessionId())
		                             .paramLine("Instance ID", instance.getId())
		                             .paramLine("Agent: ", instance.getAgentId())
		                             .end();
		emit(msgContent);
	}

	@Override
	public void printAgentResponse(final AgentInstanceOutput response)
	{
		final AuditMsg msg = buildMessage();

		msg.title("AGENT RESPONSE")
		   .threadParam()
		   .sessionParam(response.sessionId())
		   .agentInstanceParam(response.agentInstanceId())
		   .statusLine("✓ COMPLETED")
		   .sectionBreak()
		   .paramLine("Message", response.message())
		   .detailsParamLine("Data", response.data());

		emit(msg.end());
	}

	@Override
	public void speechTranscribe(final UUID sessionId, final String result)
	{
		final AuditMsg msg = buildMessage();

		msg.title("Speach to Text Transcription")
		   .threadParam()
		   .sessionParam(sessionId)
		   .sectionBreak()
		   .detailsParamLine(RESPONSE_BODY, result);

		emit(msg.end());
	}

	@Override
	public void textToSpeechCalled(final String text, final UUID sessionId)
	{
		final AuditMsg msg = buildMessage();

		msg.title("Text to speech called")
		   .threadParam()
		   .sessionParam(sessionId)
		   .sectionBreak()
		   .detailsParamLine("Text", text);

		emit(msg.end());
	}

	private @NonNull String getStatusValue(final ResponseEntity<?> response)
	{
		if (response.getStatusCode().is2xxSuccessful())
		{
			return "✓ SUCCESS";
		}
		else if (response.getStatusCode().is4xxClientError())
		{
			return "⚠ CLIENT ERROR";
		}
		else if (response.getStatusCode().is5xxServerError())
		{
			return "❌ SERVER ERROR";
		}
		else
		{
			return "? UNKNOWN";
		}
	}

	private @NonNull String getStatusCodeValue(final ResponseEntity<?> response)
	{
		return response.getStatusCode() + " (" + response.getStatusCode().value() + ")";
	}
}
