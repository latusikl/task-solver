package pl.latusikl.tasksolver.logging;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.dto.UserInput;
import tools.jackson.databind.json.JsonMapper;

class UserFriendlyAuditLoggerTest
{

	private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

	private AuditLogger auditLogger;
	private AgentEntity testAgent;
	private UserInput testUserInput;
	private ToolCallContext testSessionData;
	private ToolResponse testToolResponse;

	@BeforeEach
	void setUp()
	{
		auditLogger = new UserFriendlyAuditLogger();

		testAgent = AgentEntity.builder()
		                       .name("TestAgent")
		                       .aiModel("gpt-4")
		                       .toolNames(List.of("tool1", "tool2"))
		                       .build();

		testUserInput = new UserInput("session-123", "Hello, AI!");

		testSessionData = new ToolCallContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new LogEmitterContext(UUID.randomUUID()), "tool-call-id");

		testToolResponse = ToolResponse.ok("Success", JSON_MAPPER.createObjectNode().put("result", "data"));
	}

	@Test
	void shouldLogAgentLoaded_whenNew()
	{
		assertDoesNotThrow(() -> auditLogger.agentLoaded(testAgent, true));
	}

	@Test
	void shouldLogAgentUpdated_whenNotNew()
	{
		assertDoesNotThrow(() -> auditLogger.agentLoaded(testAgent, false));
	}

	@Test
	void shouldLogMessageReceived()
	{
		assertDoesNotThrow(() -> auditLogger.messageReceived(testUserInput));
	}

	@Test
	void shouldLogSessionCreated()
	{
		assertDoesNotThrow(() -> auditLogger.sessionCreated("session-123", "orchestrator-456", "AgentTemplate"));
	}

	@Test
	void shouldLogApiResponseSuccess()
	{
		final ResponseEntity<String> response = new ResponseEntity<>("Success body", HttpStatus.OK);

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, "session-123"));
	}

	@Test
	void shouldLogApiResponseClientError()
	{
		final ResponseEntity<String> response = new ResponseEntity<>("Bad Request", HttpStatus.BAD_REQUEST);

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, "session-123"));
	}

	@Test
	void shouldLogApiResponseServerError()
	{
		final ResponseEntity<String> response = new ResponseEntity<>("Internal Error", HttpStatus.INTERNAL_SERVER_ERROR);

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, "session-123"));
	}

	@Test
	void shouldLogApiResponseWithNullBody()
	{
		final ResponseEntity<String> response = ResponseEntity.status(HttpStatus.NO_CONTENT).build();

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, "session-123"));
	}

	@Test
	void shouldLogApiResponseWithNullSessionId()
	{
		final ResponseEntity<String> response = new ResponseEntity<>("Body", HttpStatus.OK);

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, (String) null));
	}

	@Test
	void shouldLogToolCall()
	{
		assertDoesNotThrow(() -> auditLogger.printToolCall("MyTool", "tool-123", "{\"arg\": \"value\"}", testSessionData));
	}

	@Test
	void shouldLogToolCallWithNullSession()
	{
		assertDoesNotThrow(() -> auditLogger.printToolCall("MyTool", "tool-123", "{\"arg\": \"value\"}", null));
	}

	@Test
	void shouldLogToolCallWithNullArguments()
	{
		assertDoesNotThrow(() -> auditLogger.printToolCall("MyTool", "tool-123", null, testSessionData));
	}

	@Test
	void shouldLogToolResponse_twoParamVersion()
	{
		assertDoesNotThrow(() -> auditLogger.printToolResponse(testSessionData,
				new ToolCallResponse(testToolResponse, "tool-call-123", AgentLoopState.TOOL_CONTINUE)));
	}

	@Test
	void shouldLogToolResponse_twoParamVersionWithNullSession()
	{
		assertDoesNotThrow(() -> auditLogger.printToolResponse(null,
				new ToolCallResponse(testToolResponse, "tool-call-123", AgentLoopState.TOOL_CONTINUE)));
	}

	@Test
	void shouldLogToolResponse_threeParamVersion()
	{
		assertDoesNotThrow(() -> auditLogger.printToolResponse("tool-call-123", testToolResponse, "session-123"));
	}

	@Test
	void shouldLogToolResponse_threeParamVersionWithNullSessionId()
	{
		assertDoesNotThrow(() -> auditLogger.printToolResponse("tool-call-123", testToolResponse, null));
	}

	@Test
	void shouldLogToolResponseWithError()
	{
		final ToolResponse errorResponse = ToolResponse.err("Something went wrong");

		assertDoesNotThrow(() -> auditLogger.printToolResponse("tool-call-456", errorResponse, "session-123"));
	}

	@Test
	void shouldLogToolResponseWithData()
	{
		final ToolResponse dataResponse = ToolResponse.ok(null, JSON_MAPPER.createObjectNode().put("result", "success"));

		assertDoesNotThrow(() -> auditLogger.printToolResponse("tool-call-789", dataResponse, "session-123"));
	}

	@Test
	void shouldLogToolResponseWithMessage()
	{
		final ToolResponse msgResponse = ToolResponse.ok("Operation completed successfully");

		assertDoesNotThrow(() -> auditLogger.printToolResponse("tool-call-101", msgResponse, "session-123"));
	}

	@Test
	void shouldLogToolResponseWithMessageAndData()
	{
		final ToolResponse fullResponse = ToolResponse.ok("Processed", JSON_MAPPER.createObjectNode().put("count", 10));

		assertDoesNotThrow(() -> auditLogger.printToolResponse("tool-call-202", fullResponse, "session-123"));
	}

	@Test
	void shouldHandleComplexObjectInApiResponse()
	{
		final var complexBody = new Object()
		{
			public final String name = "Test";
			public final int value = 42;
		};
		final ResponseEntity<Object> response = new ResponseEntity<>(complexBody, HttpStatus.OK);

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, "session-123"));
	}

	@Test
	void shouldHandleLongResponseBody()
	{
		final String longBody = "x".repeat(1000);
		final ResponseEntity<String> response = new ResponseEntity<>(longBody, HttpStatus.OK);

		assertDoesNotThrow(() -> auditLogger.printApiResponse(response, "session-123"));
	}

	@Test
	void shouldHandleLongMessage()
	{
		final UserInput longInput = new UserInput("session-123", "m".repeat(1000));

		assertDoesNotThrow(() -> auditLogger.messageReceived(longInput));
	}

	@Test
	void shouldHandleSpecialCharactersInToolArguments()
	{
		final String specialArgs = "{\"text\": \"Line1\\nLine2\\nLine3\"}";

		assertDoesNotThrow(() -> auditLogger.printToolCall("MyTool", "tool-123", specialArgs, testSessionData));
	}

	@Test
	void shouldHandleSessionDataWithAllFields()
	{
		final UUID sessionId = UUID.randomUUID();
		final UUID agentInstanceId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();
		final ToolCallContext fullSessionData = new ToolCallContext(sessionId, agentInstanceId, agentId, new LogEmitterContext(sessionId), "tool-call-id");

		assertDoesNotThrow(() -> auditLogger.printToolCall("Tool", "id", "args", fullSessionData));
	}

	@Test
	void shouldLogAgentResponse()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(
				UUID.randomUUID(),
				UUID.randomUUID(),
				"Agent completed task",
				JSON_MAPPER.createObjectNode().put("result", "success"),
				AgentLoopState.AGENT_STOP
		);

		assertDoesNotThrow(() -> auditLogger.printAgentResponse(output));
	}

	@Test
	void shouldLogAgentResponseWithNullData()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(
				UUID.randomUUID(),
				UUID.randomUUID(),
				"Agent completed task",
				null,
				AgentLoopState.AGENT_STOP
		);

		assertDoesNotThrow(() -> auditLogger.printAgentResponse(output));
	}

	@Test
	void shouldLogAgentResponseWithNullMessage()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(
				UUID.randomUUID(),
				UUID.randomUUID(),
				null,
				JSON_MAPPER.createObjectNode().put("status", "done"),
				AgentLoopState.AGENT_STOP
		);

		assertDoesNotThrow(() -> auditLogger.printAgentResponse(output));
	}
}
