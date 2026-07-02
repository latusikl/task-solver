package pl.latusikl.tasksolver.tools.impl.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.dto.PlanStatus;
import pl.latusikl.tasksolver.plan.dto.PlanStepDto;
import pl.latusikl.tasksolver.plan.dto.PlanStepStatus;
import pl.latusikl.tasksolver.plan.exception.PlanNotFoundException;
import pl.latusikl.tasksolver.plan.model.PlanOperation;
import pl.latusikl.tasksolver.plan.service.PlanService;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;

@ExtendWith(MockitoExtension.class)
class PlanToolTest
{
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	@Mock
	private PlanService planService;

	@InjectMocks
	private PlanTool tool;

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
	void shouldFailValidationWhenSetCalledWithoutSteps()
	{
		// given
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.SET;
		params.steps = null;

		// when
		final Set<ConstraintViolation<PlanTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).hasSize(1);
		assertThat(violations.iterator().next().getMessage()).contains("steps is required");
	}

	@Test
	void shouldFailValidationWhenSetCalledWithEmptySteps()
	{
		// given
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.SET;
		params.steps = List.of();

		// when
		final Set<ConstraintViolation<PlanTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).hasSize(1);
	}

	@Test
	void shouldFailValidationWhenAdvanceCalledWithSteps()
	{
		// given
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.ADVANCE;
		params.steps = List.of("oops");

		// when
		final Set<ConstraintViolation<PlanTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).hasSize(1);
	}

	@Test
	void shouldPassValidationWhenSetCalledWithSteps()
	{
		// given
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.SET;
		params.steps = List.of("a");

		// when
		final Set<ConstraintViolation<PlanTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).isEmpty();
	}

	@Test
	void shouldPassValidationWhenAdvanceCalledWithoutSteps()
	{
		// given
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.ADVANCE;
		params.steps = null;

		// when
		final Set<ConstraintViolation<PlanTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).isEmpty();
	}

	@Test
	void shouldDelegateToServiceWhenSetCalled()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.SET;
		params.steps = List.of("a", "b");
		final PlanDto dto = new PlanDto(ctx.agentInstanceId(), List.of(), 0, 2, PlanStatus.NOT_STARTED, null);
		when(planService.set(ctx.sessionId(), ctx.agentInstanceId(), params.steps)).thenReturn(dto);

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().message()).isEqualTo("Plan stored with 2 step(s).");
		assertThat(response.isToolStop()).isFalse();
	}

	@Test
	void shouldDelegateToServiceWhenAdvanceCalled()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.ADVANCE;
		final List<PlanStepDto> steps = List.of(
				new PlanStepDto(0, "first step", PlanStepStatus.DONE),
				new PlanStepDto(1, "second step", PlanStepStatus.IN_PROGRESS),
				new PlanStepDto(2, "third step", PlanStepStatus.PENDING)
		);
		final PlanDto dto = new PlanDto(ctx.agentInstanceId(), steps, 1, 3, PlanStatus.IN_PROGRESS, null);
		when(planService.advance(ctx.sessionId(), ctx.agentInstanceId())).thenReturn(dto);

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().data()).isNotNull();
		assertThat(response.isToolStop()).isFalse();
	}

	@Test
	void shouldReturnErrorWhenAdvanceFailsWithIllegalState()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.ADVANCE;
		when(planService.advance(ctx.sessionId(), ctx.agentInstanceId()))
				.thenThrow(new IllegalStateException("Plan already complete; nothing to advance."));

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isFalse();
		assertThat(response.response().error()).contains("complete");
	}

	@Test
	void shouldReturnErrorWhenAdvanceCalledOnMissingPlan()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.ADVANCE;
		when(planService.advance(ctx.sessionId(), ctx.agentInstanceId()))
				.thenThrow(new PlanNotFoundException(ctx.agentInstanceId()));

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isFalse();
		assertThat(response.response().error()).contains("SET");
	}

	@Test
	void shouldDelegateToServiceWhenReadCalled()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.READ;
		final PlanDto dto = new PlanDto(ctx.agentInstanceId(), List.of(), 0, 0, PlanStatus.NOT_STARTED, null);
		when(planService.read(ctx.agentInstanceId())).thenReturn(dto);

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().data()).isSameAs(dto);
		verify(planService, never()).set(any(), any(), any());
		verify(planService, never()).advance(any(), any());
		verify(planService, never()).reset(any(), any());
	}

	@Test
	void shouldReturnErrorWhenReadCalledOnMissingPlan()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.READ;
		when(planService.read(ctx.agentInstanceId())).thenThrow(new PlanNotFoundException(ctx.agentInstanceId()));

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isFalse();
		assertThat(response.response().error()).contains("SET");
	}

	@Test
	void shouldReturnCurrentStepDescriptionWhenCurrentCalledOnInProgressPlan()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.CURRENT;
		final PlanDto dto = new PlanDto(ctx.agentInstanceId(),
				List.of(new pl.latusikl.tasksolver.plan.dto.PlanStepDto(0, "first", pl.latusikl.tasksolver.plan.dto.PlanStepStatus.DONE),
						new pl.latusikl.tasksolver.plan.dto.PlanStepDto(1, "second", pl.latusikl.tasksolver.plan.dto.PlanStepStatus.IN_PROGRESS),
						new pl.latusikl.tasksolver.plan.dto.PlanStepDto(2, "third", pl.latusikl.tasksolver.plan.dto.PlanStepStatus.PENDING)),
				2, 3, PlanStatus.IN_PROGRESS, null);
		when(planService.read(ctx.agentInstanceId())).thenReturn(dto);

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().message()).contains("2/3");
		assertThat(response.response().data()).isInstanceOf(PlanTool.CurrentStepDto.class);
		assertThat(((PlanTool.CurrentStepDto) response.response().data()).currentStepDescription()).isEqualTo("second");
	}

	@Test
	void shouldReturnNoCurrentStepWhenCurrentCalledOnNotStartedPlan()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.CURRENT;
		final PlanDto dto = new PlanDto(ctx.agentInstanceId(), List.of(), 0, 2, PlanStatus.NOT_STARTED, null);
		when(planService.read(ctx.agentInstanceId())).thenReturn(dto);

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().message()).contains("not started");
		assertThat(response.response().data()).isNull();
	}

	@Test
	void shouldReturnNoCurrentStepWhenCurrentCalledOnFinishedPlan()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.CURRENT;
		final PlanDto dto = new PlanDto(ctx.agentInstanceId(), List.of(), 3, 2, PlanStatus.FINISHED, null);
		when(planService.read(ctx.agentInstanceId())).thenReturn(dto);

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		assertThat(response.response().message()).contains("finished");
		assertThat(response.response().data()).isNull();
	}

	@Test
	void shouldReturnErrorWhenCurrentCalledOnMissingPlan()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.CURRENT;
		when(planService.read(ctx.agentInstanceId())).thenThrow(new PlanNotFoundException(ctx.agentInstanceId()));

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isFalse();
		assertThat(response.response().error()).contains("SET");
	}

	@Test
	void shouldDelegateToServiceWhenResetCalled()
	{
		// given
		final ToolCallContext ctx = buildContext();
		final PlanTool.Params params = new PlanTool.Params();
		params.operation = PlanOperation.RESET;

		// when
		final ToolCallResponse response = tool.run(params, ctx);

		// then
		assertThat(response.response().success()).isTrue();
		verify(planService).reset(ctx.sessionId(), ctx.agentInstanceId());
	}

	private ToolCallContext buildContext()
	{
		final UUID sessionId = UUID.randomUUID();
		return new ToolCallContext(sessionId, UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(sessionId), "call-" + UUID.randomUUID());
	}
}
