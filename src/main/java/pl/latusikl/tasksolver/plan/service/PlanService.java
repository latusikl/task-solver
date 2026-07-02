package pl.latusikl.tasksolver.plan.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.entity.PlanEntity;
import pl.latusikl.tasksolver.plan.entity.PlanStep;
import pl.latusikl.tasksolver.plan.exception.PlanNotFoundException;
import pl.latusikl.tasksolver.plan.repository.PlanRepository;
import pl.latusikl.tasksolver.sse.SseEventService;
import pl.latusikl.tasksolver.sse.model.EventType;

@Service
@RequiredArgsConstructor
public class PlanService
{
	private final PlanRepository planRepository;
	private final ConversionService conversionService;
	private final SseEventService sseEventService;

	@Transactional
	public PlanDto set(final UUID sessionId, final UUID agentInstanceId, final List<String> stepDescriptions)
	{
		final List<PlanStep> stepList = stepDescriptions.stream()
		                                                .map(PlanStep::new)
		                                                .toList();
		final Optional<PlanEntity> existing = planRepository.findById(agentInstanceId);
		final boolean isPlanCreation = existing.isEmpty();

		final PlanEntity entity = existing.orElseGet(() -> PlanEntity.builder().agentInstanceId(agentInstanceId).build());
		entity.setSteps(stepList);
		entity.setCurrentStep(0);
		entity.setStepCount(stepList.size());

		final PlanEntity saved = planRepository.save(entity);
		final PlanDto dto = toDto(saved);

		emitIfSessionPresent(sessionId, isPlanCreation ? EventType.PLAN_CREATED : EventType.PLAN_UPDATED, dto);
		return dto;
	}

	@Transactional
	public PlanDto advance(final UUID sessionId, final UUID agentInstanceId)
	{
		final PlanEntity entity = planRepository.findById(agentInstanceId)
		                                        .orElseThrow(() -> new PlanNotFoundException(agentInstanceId));

		if (entity.getCurrentStep() > entity.getStepCount())
		{
			throw new IllegalStateException("Plan already complete; nothing to advance.");
		}
		entity.setCurrentStep(entity.getCurrentStep() + 1);
		final PlanEntity saved = planRepository.save(entity);
		final PlanDto dto = toDto(saved);

		emitIfSessionPresent(sessionId, EventType.PLAN_UPDATED, dto);
		return dto;
	}

	@Transactional(readOnly = true)
	public PlanDto read(final UUID agentInstanceId)
	{
		return planRepository.findById(agentInstanceId)
		                     .map(this::toDto)
		                     .orElseThrow(() -> new PlanNotFoundException(agentInstanceId));
	}

	@Transactional
	public void reset(final UUID sessionId, final UUID agentInstanceId)
	{
		if (!planRepository.existsById(agentInstanceId))
		{
			return;
		}
		planRepository.deleteById(agentInstanceId);
		emitIfSessionPresent(sessionId, EventType.PLAN_REMOVED, new PlanRemovedEvent(agentInstanceId));
	}

	private PlanDto toDto(final PlanEntity entity)
	{
		return conversionService.convert(entity, PlanDto.class);
	}

	private void emitIfSessionPresent(final UUID sessionId, final EventType eventType, final Object payload)
	{
		if (sessionId == null || !sseEventService.hasEmitter(sessionId))
		{
			return;
		}
		sseEventService.sendEvent(sessionId, eventType, payload);
	}

	public record PlanRemovedEvent(UUID agentInstanceId)
	{
	}
}
