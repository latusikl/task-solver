package pl.latusikl.tasksolver.plan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.convert.ConversionService;

import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.dto.PlanStatus;
import pl.latusikl.tasksolver.plan.entity.PlanEntity;
import pl.latusikl.tasksolver.plan.entity.PlanStep;
import pl.latusikl.tasksolver.plan.exception.PlanNotFoundException;
import pl.latusikl.tasksolver.plan.repository.PlanRepository;
import pl.latusikl.tasksolver.sse.SseEventService;
import pl.latusikl.tasksolver.sse.model.EventType;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest
{
	private final UUID sessionId = UUID.randomUUID();
	private final UUID instanceId = UUID.randomUUID();
	@Mock
	private PlanRepository planRepository;
	@Mock
	private ConversionService conversionService;
	@Mock
	private SseEventService sseEventService;
	@InjectMocks
	private PlanService planService;

	@Test
	void shouldPersistPlanWhenSetCalledWithValidSteps()
	{
		// given
		when(sseEventService.hasEmitter(sessionId)).thenReturn(true);
		final List<String> steps = List.of("a", "b", "c");
		when(planRepository.findById(instanceId)).thenReturn(Optional.empty());
		final PlanEntity savedEntity = entityWith(steps, 0);
		when(planRepository.save(any())).thenReturn(savedEntity);
		final PlanDto dto = dtoWith(0, 3, PlanStatus.NOT_STARTED);
		when(conversionService.convert(savedEntity, PlanDto.class)).thenReturn(dto);

		// when
		final PlanDto result = planService.set(sessionId, instanceId, steps);

		// then
		assertThat(result).isSameAs(dto);

		final ArgumentCaptor<PlanEntity> captor = ArgumentCaptor.forClass(PlanEntity.class);
		verify(planRepository).save(captor.capture());
		assertThat(captor.getValue().getAgentInstanceId()).isEqualTo(instanceId);
		assertThat(captor.getValue().getCurrentStep()).isZero();
		assertThat(captor.getValue().getStepCount()).isEqualTo(3);
		assertThat(captor.getValue().getSteps()).extracting(PlanStep::description).containsExactly("a", "b", "c");

		verify(sseEventService).sendEvent(eq(sessionId), eq(EventType.PLAN_CREATED), eq(dto));
	}

	@Test
	void shouldOverwriteAndEmitUpdatedWhenSetCalledTwice()
	{
		// given
		when(sseEventService.hasEmitter(sessionId)).thenReturn(true);
		final PlanEntity existing = entityWith(List.of("old"), 1);
		when(planRepository.findById(instanceId)).thenReturn(Optional.of(existing));
		final PlanEntity savedEntity = entityWith(List.of("x", "y"), 0);
		when(planRepository.save(any())).thenReturn(savedEntity);
		final PlanDto dto = dtoWith(0, 2, PlanStatus.NOT_STARTED);
		when(conversionService.convert(savedEntity, PlanDto.class)).thenReturn(dto);

		// when
		planService.set(sessionId, instanceId, List.of("x", "y"));

		// then
		final ArgumentCaptor<PlanEntity> captor = ArgumentCaptor.forClass(PlanEntity.class);
		verify(planRepository).save(captor.capture());
		assertThat(captor.getValue().getCurrentStep()).isZero();
		assertThat(captor.getValue().getStepCount()).isEqualTo(2);
		assertThat(captor.getValue().getSteps()).extracting(PlanStep::description).containsExactly("x", "y");

		verify(sseEventService).sendEvent(eq(sessionId), eq(EventType.PLAN_UPDATED), eq(dto));
	}

	@Test
	void shouldIncrementCurrentStepAndEmitUpdatedWhenAdvanceCalled()
	{
		// given
		when(sseEventService.hasEmitter(sessionId)).thenReturn(true);
		final PlanEntity existing = entityWith(List.of("a", "b", "c"), 1);
		when(planRepository.findById(instanceId)).thenReturn(Optional.of(existing));
		when(planRepository.save(existing)).thenReturn(existing);
		final PlanDto dto = dtoWith(2, 3, PlanStatus.IN_PROGRESS);
		when(conversionService.convert(existing, PlanDto.class)).thenReturn(dto);

		// when
		final PlanDto result = planService.advance(sessionId, instanceId);

		// then
		assertThat(result).isSameAs(dto);
		assertThat(existing.getCurrentStep()).isEqualTo(2);
		verify(sseEventService).sendEvent(eq(sessionId), eq(EventType.PLAN_UPDATED), eq(dto));
	}

	@Test
	void shouldThrowWhenAdvanceCalledPastLastStep()
	{
		// given — currentStep already > stepCount means plan complete
		final PlanEntity existing = entityWith(List.of("a", "b"), 3);
		when(planRepository.findById(instanceId)).thenReturn(Optional.of(existing));

		// when / then
		assertThatThrownBy(() -> planService.advance(sessionId, instanceId))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("complete");

		verify(planRepository, never()).save(any());
		verifyNoInteractions(sseEventService);
	}

	@Test
	void shouldThrowWhenAdvanceCalledWithNoPlan()
	{
		// given
		when(planRepository.findById(instanceId)).thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> planService.advance(sessionId, instanceId))
				.isInstanceOf(PlanNotFoundException.class);

		verify(planRepository, never()).save(any());
		verifyNoInteractions(sseEventService);
	}

	@Test
	void shouldDeleteRowAndEmitRemovedWhenResetCalled()
	{
		// given
		when(sseEventService.hasEmitter(sessionId)).thenReturn(true);
		when(planRepository.existsById(instanceId)).thenReturn(true);

		// when
		planService.reset(sessionId, instanceId);

		// then
		verify(planRepository).deleteById(instanceId);

		final ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
		verify(sseEventService).sendEvent(eq(sessionId), eq(EventType.PLAN_REMOVED), payloadCaptor.capture());
		assertThat(payloadCaptor.getValue()).isInstanceOf(PlanService.PlanRemovedEvent.class);
		assertThat(((PlanService.PlanRemovedEvent) payloadCaptor.getValue()).agentInstanceId()).isEqualTo(instanceId);
	}

	@Test
	void shouldBeNoOpWhenResetCalledAndNoPlanExists()
	{
		// given
		when(planRepository.existsById(instanceId)).thenReturn(false);

		// when
		planService.reset(sessionId, instanceId);

		// then
		verify(planRepository, never()).deleteById(any());
		verify(sseEventService, never()).sendEvent(any(), any(), any());
	}

	@Test
	void shouldThrowWhenReadCalledAndNoPlanExists()
	{
		// given
		when(planRepository.findById(instanceId)).thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> planService.read(instanceId)).isInstanceOf(PlanNotFoundException.class);
	}

	private PlanEntity entityWith(final List<String> stepDescriptions, final int currentStep)
	{
		return PlanEntity.builder()
		                 .agentInstanceId(instanceId)
		                 .steps(stepDescriptions.stream().map(PlanStep::new).toList())
		                 .currentStep(currentStep)
		                 .stepCount(stepDescriptions.size())
		                 .build();
	}

	private PlanDto dtoWith(final int currentStep, final int stepCount, final PlanStatus status)
	{
		return new PlanDto(instanceId, List.of(), currentStep, stepCount, status, null);
	}
}
