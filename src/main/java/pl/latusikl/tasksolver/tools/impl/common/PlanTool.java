package pl.latusikl.tasksolver.tools.impl.common;

import static pl.latusikl.tasksolver.tools.api.model.ToolCallResponse.proceed;

import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.exception.PlanNotFoundException;
import pl.latusikl.tasksolver.plan.model.PlanOperation;
import pl.latusikl.tasksolver.plan.service.PlanService;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@FunctionTool(
		name = "plan-tool",
		summary = "Manage the plan of actions",
		description = """
				Use to manage multistep plan and follow the progress.
				Operations:
				- `SET`: store a new plan or replaces the existing one
				- `ADVANCE`: mark the current step done and move to the next one
				- `READ`: return full plan with and the overall plan status
				- `RESET`: delete the current plan
				- `CURRENT`: returns current step of the plan
				""",
		paramsClass = PlanTool.Params.class
)
@RequiredArgsConstructor
public class PlanTool implements AnnotationDrivenTool<PlanTool.Params>
{
	private final PlanService planService;

	public static class Params
	{
		@NotNull(message = "operation parameter is required")
		@ToolParam(description = "The plan operation to perform: SET, ADVANCE, READ, CURRENT or RESET.")
		public PlanOperation operation;

		@ToolParam(description = "Ordered JSON Array of steps. Required for SET; must be omitted for ADVANCE / READ / RESET / CURRENT.", required = false)
		public List<String> steps;

		@AssertTrue(message = "steps is required when operation=SET and must be empty/null for other operations")
		public boolean isStepsConsistentWithOperation()
		{
			if (operation == null)
			{
				return true;
			}
			return switch (operation)
			{
				case SET -> steps != null && !steps.isEmpty();
				case ADVANCE, READ, RESET, CURRENT -> steps == null || steps.isEmpty();
			};
		}
	}

	@Override
	public ToolCallResponse run(final Params params, final ToolCallContext ctx)
	{
		try
		{
			return switch (params.operation)
			{
				case SET -> handleSet(params, ctx);
				case ADVANCE -> handleAdvance(ctx);
				case READ -> handleRead(ctx);
				case RESET -> handleReset(ctx);
				case CURRENT -> handleCurrent(ctx);
			};
		}
		catch (final PlanNotFoundException _)
		{
			return proceed(ToolResponse.err("No plan exists; Call SET first"), ctx);
		}
	}

	private ToolCallResponse handleSet(final Params params, final ToolCallContext ctx)
	{
		final PlanDto dto = planService.set(ctx.sessionId(), ctx.agentInstanceId(), params.steps);
		return proceed(ToolResponse.ok("Plan stored with %d step(s).".formatted(dto.stepCount())), ctx);
	}

	private ToolCallResponse handleAdvance(final ToolCallContext ctx)
	{
		try
		{
			final PlanDto plan = planService.advance(ctx.sessionId(), ctx.agentInstanceId());
			final String msg = "Moved to %d/%d.".formatted(plan.currentStep(), plan.stepCount());
			return proceed(ToolResponse.ok(msg, new CurrentStepDto(plan.currentStepDesc())), ctx);
		}
		catch (final IllegalStateException e)
		{
			return proceed(ToolResponse.err(e.getMessage()), ctx);
		}
	}

	private ToolCallResponse handleRead(final ToolCallContext ctx)
	{
		final PlanDto dto = planService.read(ctx.agentInstanceId());
		return proceed(ToolResponse.ok(dto), ctx);
	}

	private ToolCallResponse handleReset(final ToolCallContext ctx)
	{
		planService.reset(ctx.sessionId(), ctx.agentInstanceId());
		return proceed(ToolResponse.ok("Plan reset"), ctx);
	}

	private ToolCallResponse handleCurrent(final ToolCallContext ctx)
	{
		final PlanDto dto = planService.read(ctx.agentInstanceId());

		return switch (dto.status())
		{
			case FINISHED -> proceed(ToolResponse.ok("Plan is finished. No current step."), ctx);
			case NOT_STARTED -> proceed(ToolResponse.ok("Plan is not started. No current step."), ctx);
			case IN_PROGRESS ->
			{
				final String currentStepDesc = dto.steps().get(dto.currentStep() - 1).description();
				final CurrentStepDto currentStepDto = new CurrentStepDto(currentStepDesc);
				final var toolResp = ToolResponse.ok("Step %d/%d".formatted(dto.currentStep(), dto.stepCount()), currentStepDto);
				yield proceed(toolResp, ctx);
			}
		};
	}

	record CurrentStepDto(String currentStepDescription)
	{
	}

}
