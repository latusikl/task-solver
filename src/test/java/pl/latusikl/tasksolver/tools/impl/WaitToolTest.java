package pl.latusikl.tasksolver.tools.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.common.WaitTool;

class WaitToolTest
{
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	private final WaitTool tool = new WaitTool();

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
	void shouldReturnSuccessResponse_whenValidSecondsProvided()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final WaitTool.Params params = new WaitTool.Params();
		params.timeToWaitSeconds = 1;

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertTrue(result.response().success());
		assertTrue(result.response().message().contains("1"));
		assertFalse(result.isToolStop());
	}

	@Test
	void shouldSucceedAtMinimumBoundaryValue()
	{
		// given
		final WaitTool.Params params = new WaitTool.Params();
		params.timeToWaitSeconds = 1;

		// when
		final Set<ConstraintViolation<WaitTool.Params>> violations = validator.validate(params);

		// then
		assertTrue(violations.isEmpty());
	}

	@Test
	void shouldSucceedAtMaximumBoundaryValue()
	{
		// given
		final WaitTool.Params params = new WaitTool.Params();
		params.timeToWaitSeconds = 60;

		// when
		final Set<ConstraintViolation<WaitTool.Params>> violations = validator.validate(params);

		// then
		assertTrue(violations.isEmpty());
	}

	@Test
	void shouldFailValidationWhenSecondsAreBelowMinimum()
	{
		// given
		final WaitTool.Params params = new WaitTool.Params();
		params.timeToWaitSeconds = 0;

		// when
		final Set<ConstraintViolation<WaitTool.Params>> violations = validator.validate(params);

		// then
		assertEquals(1, violations.size());
	}

	@Test
	void shouldFailValidationWhenSecondsAreAboveMaximum()
	{
		// given
		final WaitTool.Params params = new WaitTool.Params();
		params.timeToWaitSeconds = 601;

		// when
		final Set<ConstraintViolation<WaitTool.Params>> violations = validator.validate(params);

		// then
		assertEquals(1, violations.size());
	}

	private ToolCallContext buildContext()
	{
		final UUID sessionId = UUID.randomUUID();
		return new ToolCallContext(sessionId, UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(sessionId), "call-" + UUID.randomUUID());
	}
}
