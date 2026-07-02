package pl.latusikl.tasksolver.tools.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import pl.latusikl.tasksolver.hub.HubClient;
import pl.latusikl.tasksolver.hub.dto.HubActionRequest;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.dto.VerifyRequestDto;
import pl.latusikl.tasksolver.tools.api.exception.ToolExecutionException;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.common.HubVerifyingTool;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class HubVerifyingToolTest
{
	private static final String API_KEY = "test-api-key";
	private static final String TASK_NAME = "task-0501";

	@Mock
	private HubClient hubClient;

	private HubVerifyingTool tool;
	private ToolCallContext ctx;
	private JsonNode sampleAnswerData;

	@BeforeEach
	void setUp() throws Exception
	{
		tool = new HubVerifyingTool(hubClient, API_KEY);

		final UUID sessionId = UUID.randomUUID();
		ctx = new ToolCallContext(sessionId, UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(sessionId), "call-" + UUID.randomUUID());

		sampleAnswerData = new ObjectMapper().readTree("{\"key\":\"value\"}");
	}

	@Test
	void shouldReturnSuccessWithResponse_whenSingleValidRequestProvided() throws Exception
	{
		// given
		final JsonNode responseData = new ObjectMapper().readTree("{\"result\":\"ok\"}");
		final VerifyRequestDto request = new VerifyRequestDto("req-1", sampleAnswerData);

		final HubVerifyingTool.Params params = new HubVerifyingTool.Params();
		params.taskName = TASK_NAME;
		params.verifyRequests = List.of(request);

		when(hubClient.sendActionRequest(any(HubActionRequest.class), eq(ctx.sessionId()), eq(JsonNode.class)))
				.thenReturn(ResponseEntity.ok(responseData));

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertTrue(result.response().success());
		verify(hubClient, times(1)).sendActionRequest(any(HubActionRequest.class), eq(ctx.sessionId()), eq(JsonNode.class));
	}

	@Test
	void shouldCallHubForEachRequest_whenMultipleRequestsProvided() throws Exception
	{
		// given
		final JsonNode responseData = new ObjectMapper().readTree("{\"result\":\"ok\"}");
		final VerifyRequestDto request1 = new VerifyRequestDto("req-1", sampleAnswerData);
		final VerifyRequestDto request2 = new VerifyRequestDto("req-2", sampleAnswerData);

		final HubVerifyingTool.Params params = new HubVerifyingTool.Params();
		params.taskName = TASK_NAME;
		params.verifyRequests = List.of(request1, request2);

		when(hubClient.sendActionRequest(any(HubActionRequest.class), eq(ctx.sessionId()), eq(JsonNode.class)))
				.thenReturn(ResponseEntity.ok(responseData));

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertTrue(result.response().success());
		verify(hubClient, times(2)).sendActionRequest(any(HubActionRequest.class), eq(ctx.sessionId()), eq(JsonNode.class));
	}

	@Test
	void shouldReturnError_whenRequestHasMissingId()
	{
		// given
		final VerifyRequestDto requestWithNullId = new VerifyRequestDto(null, sampleAnswerData);

		final HubVerifyingTool.Params params = new HubVerifyingTool.Params();
		params.taskName = TASK_NAME;
		params.verifyRequests = List.of(requestWithNullId);

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertFalse(result.response().success());
		assertNotNull(result.response().error());
		verify(hubClient, never()).sendActionRequest(any(), any(), any());
	}

	@Test
	void shouldReturnError_whenRequestHasMissingAnswerData()
	{
		// given
		final VerifyRequestDto requestWithNullAnswer = new VerifyRequestDto("req-1", null);

		final HubVerifyingTool.Params params = new HubVerifyingTool.Params();
		params.taskName = TASK_NAME;
		params.verifyRequests = List.of(requestWithNullAnswer);

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertFalse(result.response().success());
		assertNotNull(result.response().error());
		verify(hubClient, never()).sendActionRequest(any(), any(), any());
	}

	@Test
	void shouldReturnError_whenHubApiThrowsException()
	{
		// given
		final VerifyRequestDto request = new VerifyRequestDto("req-1", sampleAnswerData);

		final HubVerifyingTool.Params params = new HubVerifyingTool.Params();
		params.taskName = TASK_NAME;
		params.verifyRequests = List.of(request);

		when(hubClient.sendActionRequest(any(HubActionRequest.class), eq(ctx.sessionId()), eq(JsonNode.class)))
				.thenThrow(new ToolExecutionException("Hub API error"));

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertFalse(result.response().success());
		assertNotNull(result.response().error());
		assertTrue(result.response().error().contains("req-1"));
	}
}
