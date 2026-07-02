package pl.latusikl.tasksolver.agent.service.instance;

import java.util.Objects;
import java.util.UUID;

import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreateDtoWithAgent;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreationDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceInvalidStateException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceNotFoundException;
import pl.latusikl.tasksolver.agent.repository.AgentInstanceRepository;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.logging.AuditLogger;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentInstanceService
{
	private final AgentInstanceRepository agentInstanceRepository;
	private final AgentService agentService;
	private final ConversionService conversionService;
	private final AuditLogger auditLogger;

	@Transactional
	public AgentInstanceEntity create(final AgentInstanceCreationDto instanceCreationDto)
	{
		if (isCreateOrchestratorWhenExist(instanceCreationDto))
		{
			throw new AgentDefinitionInvalidException("Orchestrator already exist for this session: " + instanceCreationDto.sessionId());
		}

		final AgentEntity agent = agentService.getById(instanceCreationDto.agentId());

		final AgentInstanceEntity instanceToSave = conversionService.convert(new AgentInstanceCreateDtoWithAgent(instanceCreationDto, agent), AgentInstanceEntity.class);
		Objects.requireNonNull(instanceToSave, "Failed to convert AgentInstanceCreationDto to AgentInstanceEntity");
		final AgentInstanceEntity savedInstance = agentInstanceRepository.saveAndFlush(instanceToSave);

		auditLogger.agentInstanceCreated(savedInstance);

		return savedInstance;
	}

	private boolean isCreateOrchestratorWhenExist(final AgentInstanceCreationDto instanceCreationDto)
	{
		return Boolean.TRUE.equals(instanceCreationDto.isOrchestrator())
				&& agentInstanceRepository.existsBySessionIdAndIsOrchestratorTrue(instanceCreationDto.sessionId());
	}

	public AgentInstanceEntity getById(final UUID instanceId)
	{
		return agentInstanceRepository.findById(instanceId)
		                              .orElseThrow(() -> new AgentInstanceNotFoundException(instanceId));
	}

	public AgentInstanceEntity changeState(final AgentInstanceEntity instanceEntity, final AgentInstanceState state)
	{
		instanceEntity.setState(state);
		return agentInstanceRepository.saveAndFlush(instanceEntity);
	}

	@Transactional
	public void incrementToolCallCounter(final UUID instanceId)
	{
		final AgentInstanceEntity instance = getById(instanceId);
		instance.setToolCallsCounter(instance.getToolCallsCounter() + 1);
		agentInstanceRepository.save(instance);
	}

	public AgentInstanceEntity terminate(final UUID instanceId, final String reason)
	{
		final AgentInstanceEntity instance = getById(instanceId);
		return terminateInternal(instance, reason);
	}

	private AgentInstanceEntity terminateInternal(final AgentInstanceEntity instance, final String reason)
	{
		if (instance.getState() == AgentInstanceState.RUNNING)
		{
			if (instance.isOrchestrator())
			{
				instance.setState(AgentInstanceState.STOP);
			}
			else
			{
				instance.setState(AgentInstanceState.FAILED);
			}
			instance.setFinishReason(reason);
			final AgentInstanceEntity savedInstance = agentInstanceRepository.save(instance);
			log.info("Terminated agent instance: {}", instance.getId());
			return savedInstance;
		}

		log.warn("Termination skipped for agent with id {} . Current state: {} cannot be terminated", instance.getId(), instance.getState());
		return instance;
	}

	public void terminateAllAgentsForSession(final UUID sessionId, final String reason)
	{
		agentInstanceRepository.findAllBySessionIdAndState(sessionId, AgentInstanceState.RUNNING)
		                       .forEach(instance -> terminateInternal(instance, reason));
	}

	public void terminateAllSubagentsForSession(final UUID sessionId, final String reason)
	{
		agentInstanceRepository.findAllBySessionIdAndStateAndIsOrchestrator(sessionId, AgentInstanceState.RUNNING, false)
		                       .forEach(instance -> terminateInternal(instance, reason));
	}

	public AgentInstanceEntity stopInstance(final UUID instanceId, final String reason)
	{
		final AgentInstanceEntity instance = getById(instanceId);

		if (instance.getState() == AgentInstanceState.RUNNING)
		{
			instance.setState(AgentInstanceState.STOP);
			instance.setFinishReason(reason);
			final AgentInstanceEntity savedInstance = agentInstanceRepository.save(instance);
			log.info("Stopped agent instance: {}", instanceId);
			return savedInstance;
		}

		throw new AgentInstanceInvalidStateException("Only RUNNING instances can be stopped. Current state: " + instance.getState());

	}

	public void stopOrchestratorAgent(final UUID sessionId, final String reason)
	{
		final AgentInstanceEntity orchestrator = agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId)
		                                                                .orElseThrow(() -> new AgentInstanceNotFoundException(
				                                                                "Failed to find the orchestrator agent for session %s".formatted(sessionId.toString())));

		if (orchestrator.getState() == AgentInstanceState.RUNNING)
		{
			orchestrator.setState(AgentInstanceState.STOP);
			orchestrator.setFinishReason(reason);
			agentInstanceRepository.save(orchestrator);
		}
		else
		{
			throw new AgentInstanceInvalidStateException("Only RUNNING orchestrator instance can be stopped. Current state: " + orchestrator.getState());
		}

	}

	public AgentInstanceEntity getOrchestratorForSession(final UUID sessionId)
	{
		return agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId)
		                              .orElseThrow(() -> new AgentInstanceNotFoundException("Failed to find the orchestrator agent for session %s".formatted(sessionId.toString())));
	}

}
