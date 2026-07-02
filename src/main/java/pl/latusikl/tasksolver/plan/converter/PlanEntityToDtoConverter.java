package pl.latusikl.tasksolver.plan.converter;

import java.util.List;
import java.util.stream.IntStream;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.dto.PlanStatus;
import pl.latusikl.tasksolver.plan.dto.PlanStepDto;
import pl.latusikl.tasksolver.plan.dto.PlanStepStatus;
import pl.latusikl.tasksolver.plan.entity.PlanEntity;
import pl.latusikl.tasksolver.plan.entity.PlanStep;

@Component
public class PlanEntityToDtoConverter implements Converter<PlanEntity, PlanDto>
{
	@Override
	public PlanDto convert(final PlanEntity source)
	{
		final List<PlanStep> steps = source.getSteps();
		final int currentStep = source.getCurrentStep();
		final int stepCount = source.getStepCount();

		final List<PlanStepDto> stepDtos = IntStream.range(0, steps.size())
		                                            .mapToObj(i -> new PlanStepDto(i, steps.get(i).description(), stepStatus(i, currentStep)))
		                                            .toList();

		return new PlanDto(source.getAgentInstanceId(), stepDtos, currentStep, stepCount, planStatus(currentStep, stepCount), source.getUpdatedAt());
	}

	private static PlanStepStatus stepStatus(final int zeroBasedIndex, final int currentStep)
	{
		final int oneBasedIndex = zeroBasedIndex + 1;
		if (oneBasedIndex < currentStep)
		{
			return PlanStepStatus.DONE;
		}
		if (oneBasedIndex == currentStep)
		{
			return PlanStepStatus.IN_PROGRESS;
		}
		return PlanStepStatus.PENDING;
	}

	private static PlanStatus planStatus(final int currentStep, final int stepCount)
	{
		if (currentStep == 0)
		{
			return PlanStatus.NOT_STARTED;
		}
		if (currentStep > stepCount)
		{
			return PlanStatus.FINISHED;
		}
		return PlanStatus.IN_PROGRESS;
	}
}
