package pl.latusikl.tasksolver.tools.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.common.AskUserQuestionTool;

class AskUserQuestionToolTest
{
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	private final AskUserQuestionTool tool = new AskUserQuestionTool();

	@BeforeAll
	static void initValidator()
	{
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterAll
	static void closeValidator()
	{
		if (validatorFactory != null)
		{
			validatorFactory.close();
		}
	}

	@Test
	void run_returnsStopResponseWithQuestionAsMessage()
	{
		final UUID sessionId = UUID.randomUUID();
		final UUID instanceId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();
		final String toolCallId = "call-123";
		final ToolCallContext ctx = new ToolCallContext(sessionId, instanceId, agentId,
				new LogEmitterContext(sessionId), toolCallId);

		final AskUserQuestionTool.Params params = new AskUserQuestionTool.Params();
		params.question = "Should I solve task X?";

		final ToolCallResponse result = tool.run(params, ctx);

		assertSame(AgentLoopState.TOOL_STOP, result.requestedAgentLoopState());
		assertTrue(result.isToolStop());
		assertEquals(toolCallId, result.callId());
		assertTrue(result.response().success());
		assertEquals("Should I solve task X?", result.response().message());
	}

	@Test
	void params_blankQuestion_failsValidation()
	{
		final AskUserQuestionTool.Params params = new AskUserQuestionTool.Params();
		params.question = "   ";

		final Set<ConstraintViolation<AskUserQuestionTool.Params>> violations = validator.validate(params);

		assertEquals(1, violations.size());
	}

	@Test
	void params_nullQuestion_failsValidation()
	{
		final AskUserQuestionTool.Params params = new AskUserQuestionTool.Params();
		params.question = null;

		final Set<ConstraintViolation<AskUserQuestionTool.Params>> violations = validator.validate(params);

		assertEquals(1, violations.size());
	}
}
