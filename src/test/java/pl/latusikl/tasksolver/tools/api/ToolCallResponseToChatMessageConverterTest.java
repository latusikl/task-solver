package pl.latusikl.tasksolver.tools.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ToolCallResponseToChatMessageConverterTest
{
	private static final String TOOL_CALL_ID = "call-abc";
	private static final String SERIALIZED = "{\"message\":\"ok\"}";

	@Mock
	private JsonMapper mapper;

	private ToolCallResponseToChatMessageConverter converter;

	private static ToolCallContext buildContext(final String toolCallId)
	{
		return new ToolCallContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, toolCallId);
	}

	@BeforeEach
	void setUp()
	{
		converter = new ToolCallResponseToChatMessageConverter(mapper);
	}

	@Test
	void shouldProduceToolResultMessageWhenResponseIsContinue()
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final ToolCallResponse toolCallResponse = ToolCallResponse.proceed(ToolResponse.ok("ok"), ctx);
		when(mapper.writeValueAsString(any())).thenReturn(SERIALIZED);

		// when
		final StandardMsg result = converter.convert(toolCallResponse);

		// then
		assertThat(result.getRole()).isEqualTo(BaseMsg.Role.TOOL);
		assertThat(result.getToolCallId()).isEqualTo(TOOL_CALL_ID);
		assertThat(result.getContent()).isEqualTo(SERIALIZED);
		assertThat(toolCallResponse.requestedAgentLoopState()).isEqualTo(AgentLoopState.TOOL_CONTINUE);
	}

	@Test
	void shouldProduceToolResultMessageWhenResponseIsStop()
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final ToolCallResponse toolCallResponse = ToolCallResponse.stop(ToolResponse.ok("done"), ctx);
		when(mapper.writeValueAsString(any())).thenReturn(SERIALIZED);

		// when
		final StandardMsg result = converter.convert(toolCallResponse);

		// then
		assertThat(result.getRole()).isEqualTo(BaseMsg.Role.TOOL);
		assertThat(result.getToolCallId()).isEqualTo(TOOL_CALL_ID);
		assertThat(result.getContent()).isEqualTo(SERIALIZED);
		assertThat(toolCallResponse.requestedAgentLoopState()).isEqualTo(AgentLoopState.TOOL_STOP);
	}

	@Test
	void shouldHandleNullToolResultContentWithoutThrowing()
	{
		// given
		final ToolCallContext ctx = buildContext(TOOL_CALL_ID);
		final ToolCallResponse toolCallResponse = new ToolCallResponse(null, TOOL_CALL_ID, AgentLoopState.TOOL_CONTINUE);
		when(mapper.writeValueAsString(null)).thenReturn("null");

		// when
		final StandardMsg result = converter.convert(toolCallResponse);

		// then
		assertThat(result.getContent()).isEqualTo("null");
		assertThat(result.getToolCallId()).isEqualTo(TOOL_CALL_ID);
	}
}
