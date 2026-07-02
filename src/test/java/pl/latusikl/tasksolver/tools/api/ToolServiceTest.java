package pl.latusikl.tasksolver.tools.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.tools.api.definition.FunctionToolDefinition;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.msg.MsgFunctionCall;
import pl.latusikl.tasksolver.workflow.msg.MsgToolCall;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ToolServiceTest
{
	private static final String TOOL_NAME = "my_tool";
	private static final String TOOL_CALL_ID = "call-123";

	@Mock
	private JsonMapper jsonMapper;
	@Mock
	private ToolRegistry toolRegistry;
	@Mock
	private AuditLogger auditLogger;

	private ToolService toolService;

	private static MsgToolCall buildFunctionToolCall(final String id, final String name, final String arguments)
	{
		return new MsgToolCall(id, "function", new MsgFunctionCall(name, arguments));
	}

	private static ToolCallContext buildContext(final String toolCallId)
	{
		return new ToolCallContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, toolCallId);
	}

	@BeforeEach
	void setUp()
	{
		toolService = new ToolService(jsonMapper, toolRegistry, auditLogger);
	}

	@Test
	@SuppressWarnings("unchecked")
	void shouldReturnResultWhenToolIsFoundAndExecuted() throws Exception
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final MsgToolCall toolCall = buildFunctionToolCall(TOOL_CALL_ID, TOOL_NAME, "{}");
		final Params params = new Params();
		final ToolCallResponse expected = ToolCallResponse.proceed(ToolResponse.ok("ok"), ctx);

		final FunctionToolDefinition<Params> tool = mock(FunctionToolDefinition.class);
		when(toolRegistry.hasToolByName(TOOL_NAME)).thenReturn(true);
		doReturn(tool).when(toolRegistry).getFunctionTool(TOOL_NAME);
		when(tool.paramsClass()).thenReturn(Params.class);
		when(jsonMapper.readValue("{}", Params.class)).thenReturn(params);
		when(tool.run(params, ctx)).thenReturn(expected);

		// when
		final ToolCallResponse result = toolService.callTool(toolCall, ctx);

		// then
		assertThat(result).isSameAs(expected);
		verify(tool).run(params, ctx);
	}

	@Test
	void shouldReturnErrorResponseWhenToolNameIsUnknown()
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final MsgToolCall toolCall = buildFunctionToolCall(TOOL_CALL_ID, "unknown_tool", "{}");
		when(toolRegistry.hasToolByName("unknown_tool")).thenReturn(false);

		// when
		final ToolCallResponse result = toolService.callTool(toolCall, ctx);

		// then
		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).contains("unknown_tool");
		assertThat(result.requestedAgentLoopState()).isEqualTo(AgentLoopState.TOOL_CONTINUE);
		verify(toolRegistry, never()).getFunctionTool(any());
	}

	@Test
	@SuppressWarnings("unchecked")
	void shouldExecuteToolWithNoParamsWhenParamTypeIsVoid()
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final MsgToolCall toolCall = buildFunctionToolCall(TOOL_CALL_ID, TOOL_NAME, "{}");
		final ToolCallResponse expected = ToolCallResponse.proceed(ToolResponse.ok("void ok"), ctx);

		final FunctionToolDefinition<Void> tool = mock(FunctionToolDefinition.class);
		when(toolRegistry.hasToolByName(TOOL_NAME)).thenReturn(true);
		doReturn(tool).when(toolRegistry).getFunctionTool(TOOL_NAME);
		when(tool.paramsClass()).thenReturn(Void.class);
		when(tool.run(null, ctx)).thenReturn(expected);

		// when
		final ToolCallResponse result = toolService.callTool(toolCall, ctx);

		// then
		assertThat(result).isSameAs(expected);
		verify(tool).run(null, ctx);
	}

	@Test
	@SuppressWarnings("unchecked")
	void shouldReturnAllResultsWhenMultipleToolsAreCalled() throws Exception
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final MsgToolCall call1 = buildFunctionToolCall("id-1", TOOL_NAME, "{}");
		final MsgToolCall call2 = buildFunctionToolCall("id-2", TOOL_NAME, "{}");
		final Params params = new Params();
		final ToolCallResponse resp1 = ToolCallResponse.proceed(ToolResponse.ok("first"), ctx);
		final ToolCallResponse resp2 = ToolCallResponse.proceed(ToolResponse.ok("second"), ctx);

		final FunctionToolDefinition<Params> tool = mock(FunctionToolDefinition.class);
		when(toolRegistry.hasToolByName(TOOL_NAME)).thenReturn(true);
		doReturn(tool).when(toolRegistry).getFunctionTool(TOOL_NAME);
		when(tool.paramsClass()).thenReturn(Params.class);
		when(jsonMapper.readValue("{}", Params.class)).thenReturn(params);
		when(tool.run(params, ctx)).thenReturn(resp1, resp2);

		// when
		final List<ToolCallResponse> results = toolService.callTools(List.of(call1, call2), ctx);

		// then
		assertThat(results).hasSize(2);
		assertThat(results.get(0)).isSameAs(resp1);
		assertThat(results.get(1)).isSameAs(resp2);
	}

	@Test
	@SuppressWarnings("unchecked")
	void shouldHandleOneToolFailureAndReturnRemainingResults() throws Exception
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final MsgToolCall failingCall = buildFunctionToolCall("id-fail", TOOL_NAME, "bad-json");
		final MsgToolCall succeedingCall = buildFunctionToolCall("id-ok", "other_tool", "{}");
		final Params params = new Params();
		final ToolCallResponse successResp = ToolCallResponse.proceed(ToolResponse.ok("ok"), ctx);

		final FunctionToolDefinition<Params> failTool = mock(FunctionToolDefinition.class);
		final FunctionToolDefinition<Params> okTool = mock(FunctionToolDefinition.class);

		when(toolRegistry.hasToolByName(TOOL_NAME)).thenReturn(true);
		doReturn(failTool).when(toolRegistry).getFunctionTool(TOOL_NAME);
		when(failTool.paramsClass()).thenReturn(Params.class);
		when(jsonMapper.readValue(eq("bad-json"), eq(Params.class))).thenThrow(mock(JacksonException.class));

		when(toolRegistry.hasToolByName("other_tool")).thenReturn(true);
		doReturn(okTool).when(toolRegistry).getFunctionTool("other_tool");
		when(okTool.paramsClass()).thenReturn(Params.class);
		when(jsonMapper.readValue("{}", Params.class)).thenReturn(params);
		when(okTool.run(params, ctx)).thenReturn(successResp);

		// when
		final List<ToolCallResponse> results = toolService.callTools(List.of(failingCall, succeedingCall), ctx);

		// then
		assertThat(results).hasSize(2);
		assertThat(results.get(0).response().success()).isFalse();
		assertThat(results.get(1)).isSameAs(successResp);
	}

	@Test
	@SuppressWarnings("unchecked")
	void shouldReturnErrorResponseWhenToolArgumentsAreMalformedJson() throws Exception
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final MsgToolCall toolCall = buildFunctionToolCall(TOOL_CALL_ID, TOOL_NAME, "not-json");

		final FunctionToolDefinition<Params> tool = mock(FunctionToolDefinition.class);
		when(toolRegistry.hasToolByName(TOOL_NAME)).thenReturn(true);
		doReturn(tool).when(toolRegistry).getFunctionTool(TOOL_NAME);
		when(tool.paramsClass()).thenReturn(Params.class);
		when(jsonMapper.readValue(eq("not-json"), eq(Params.class))).thenThrow(mock(JacksonException.class));

		// when
		final ToolCallResponse result = toolService.callTool(toolCall, ctx);

		// then
		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).contains("Failed to parse tool call arguments");
		assertThat(result.requestedAgentLoopState()).isEqualTo(AgentLoopState.TOOL_CONTINUE);
	}

	static class Params
	{
	}
}
