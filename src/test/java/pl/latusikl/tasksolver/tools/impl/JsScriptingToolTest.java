package pl.latusikl.tasksolver.tools.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.scripting.JsScriptService;
import pl.latusikl.tasksolver.scripting.ScriptExecutionResult;
import pl.latusikl.tasksolver.scripting.ScriptingException;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.common.JsScriptingTool;
import pl.latusikl.tasksolver.tools.impl.dto.JsScriptToolResultDto;

@ExtendWith(MockitoExtension.class)
class JsScriptingToolTest
{
	@Mock
	private JsScriptService jsScriptService;

	@InjectMocks
	private JsScriptingTool subject;

	private static JsScriptingTool.Params paramsWithScript(final String script)
	{
		final JsScriptingTool.Params params = new JsScriptingTool.Params();
		params.scriptContent = script;
		return params;
	}

	private static ToolCallContext buildContext()
	{
		final UUID sessionId = UUID.randomUUID();
		return new ToolCallContext(sessionId, UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(sessionId), "call-" + UUID.randomUUID());
	}

	@Test
	void shouldReturnSuccessResponseWithScriptResultDtoWhenScriptSucceeds()
	{
		//given
		final ToolCallContext ctx = buildContext();
		final JsScriptingTool.Params params = paramsWithScript("return 1;");
		final ScriptExecutionResult execResult = new ScriptExecutionResult(
				Optional.of("1"), "out", "err", false, false);
		when(jsScriptService.run("return 1;", ctx.toolCallId())).thenReturn(execResult);

		//when
		final ToolCallResponse response = subject.run(params, ctx);

		//then
		assertThat(response.requestedAgentLoopState()).isEqualTo(AgentLoopState.TOOL_CONTINUE);
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().data())
				.isInstanceOf(JsScriptToolResultDto.class)
				.isEqualTo(new JsScriptToolResultDto("1", "out", "err", false, false));
	}

	@Test
	void shouldReturnSuccessResponseWithNullResultWhenScriptReturnsNothing()
	{
		//given
		final ToolCallContext ctx = buildContext();
		final JsScriptingTool.Params params = paramsWithScript("let x = 1;");
		final ScriptExecutionResult execResult = new ScriptExecutionResult(
				Optional.empty(), "", "", false, false);
		when(jsScriptService.run("let x = 1;", ctx.toolCallId())).thenReturn(execResult);

		//when
		final ToolCallResponse response = subject.run(params, ctx);

		//then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().data())
				.asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.type(JsScriptToolResultDto.class))
				.satisfies(dto -> assertThat(dto.result()).isNull());
	}

	@Test
	void shouldReturnErrorResponseWithCapturedOutputWhenScriptingExceptionThrown()
	{
		//given
		final ToolCallContext ctx = buildContext();
		final JsScriptingTool.Params params = paramsWithScript("throw new Error('boom');");
		final ScriptingException ex = new ScriptingException(
				"Script [x] threw an exception",
				null,
				"captured-out",
				"captured-err",
				true,
				false);
		when(jsScriptService.run("throw new Error('boom');", ctx.toolCallId())).thenThrow(ex);

		//when
		final ToolCallResponse response = subject.run(params, ctx);

		//then
		assertThat(response.requestedAgentLoopState()).isEqualTo(AgentLoopState.TOOL_CONTINUE);
		assertThat(response.response().success()).isFalse();
		assertThat(response.response().error()).isEqualTo("Script [x] threw an exception");
		assertThat(response.response().data())
				.isEqualTo(new JsScriptToolResultDto(null, "captured-out", "captured-err", true, false));
	}

	@Test
	void shouldPassToolCallIdAsScriptIdToService()
	{
		//given
		final ToolCallContext ctx = buildContext();
		final JsScriptingTool.Params params = paramsWithScript("return 1;");
		when(jsScriptService.run(eq("return 1;"), eq(ctx.toolCallId())))
				.thenReturn(new ScriptExecutionResult(Optional.of("1"), "", "", false, false));

		//when
		subject.run(params, ctx);

		//then
		verify(jsScriptService).run("return 1;", ctx.toolCallId());
	}

	@Test
	void shouldPropagateTruncationFlagsInResponsePayload()
	{
		//given
		final ToolCallContext ctx = buildContext();
		final JsScriptingTool.Params params = paramsWithScript("return 1;");
		final ScriptExecutionResult execResult = new ScriptExecutionResult(
				Optional.of("1"), "out", "err", true, true);
		when(jsScriptService.run("return 1;", ctx.toolCallId())).thenReturn(execResult);

		//when
		final ToolCallResponse response = subject.run(params, ctx);

		//then
		assertThat(response.response().data())
				.isEqualTo(new JsScriptToolResultDto("1", "out", "err", true, true));
	}
}
