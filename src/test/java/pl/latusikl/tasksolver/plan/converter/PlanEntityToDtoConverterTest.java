package pl.latusikl.tasksolver.plan.converter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.dto.PlanStatus;
import pl.latusikl.tasksolver.plan.dto.PlanStepStatus;
import pl.latusikl.tasksolver.plan.entity.PlanEntity;
import pl.latusikl.tasksolver.plan.entity.PlanStep;

class PlanEntityToDtoConverterTest
{
	private final PlanEntityToDtoConverter converter = new PlanEntityToDtoConverter();

	private static PlanEntity entity(final List<String> stepDescriptions, final int currentStep, final int stepCount)
	{
		return PlanEntity.builder()
		                 .agentInstanceId(UUID.randomUUID())
		                 .steps(stepDescriptions.stream().map(PlanStep::new).toList())
		                 .currentStep(currentStep)
		                 .stepCount(stepCount)
		                 .build();
	}

	@Test
	void shouldReturnNotStartedAndAllPendingWhenCurrentStepIsZero()
	{
		// given
		final PlanEntity entity = entity(List.of("a", "b"), 0, 2);

		// when
		final PlanDto dto = converter.convert(entity);

		// then
		assertThat(dto.status()).isEqualTo(PlanStatus.NOT_STARTED);
		assertThat(dto.steps()).extracting("status").containsExactly(PlanStepStatus.PENDING, PlanStepStatus.PENDING);
	}

	@Test
	void shouldMarkStepsBeforeCurrentAsDoneAndAtCurrentAsInProgress()
	{
		// given — currentStep=2 means step at index 1 (1-based: 2) is in progress
		final PlanEntity entity = entity(List.of("a", "b", "c"), 2, 3);

		// when
		final PlanDto dto = converter.convert(entity);

		// then
		assertThat(dto.status()).isEqualTo(PlanStatus.IN_PROGRESS);
		assertThat(dto.steps()).extracting("status")
		                       .containsExactly(PlanStepStatus.DONE, PlanStepStatus.IN_PROGRESS, PlanStepStatus.PENDING);
	}

	@Test
	void shouldReturnFinishedAndAllDoneWhenCurrentStepExceedsStepCount()
	{
		// given
		final PlanEntity entity = entity(List.of("a", "b"), 3, 2);

		// when
		final PlanDto dto = converter.convert(entity);

		// then
		assertThat(dto.status()).isEqualTo(PlanStatus.FINISHED);
		assertThat(dto.steps()).extracting("status").containsExactly(PlanStepStatus.DONE, PlanStepStatus.DONE);
	}
}
