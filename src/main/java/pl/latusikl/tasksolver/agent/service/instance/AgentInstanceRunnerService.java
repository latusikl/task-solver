package pl.latusikl.tasksolver.agent.service.instance;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceInvalidStateException;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;

@Service
@Slf4j
@RequiredArgsConstructor
public class AgentInstanceRunnerService
{
	private final AgentInstanceExecutor instanceExecutor;
	private final AgentInstanceService instanceService;

	public CompletableFuture<AgentInstanceOutput> runAsync(final InstanceExecutionCtx inputData)
	{
		setInstanceAsRunning(inputData.instanceId());
		return instanceExecutor.execAsync(inputData);
	}

	public AgentInstanceOutput runSync(final InstanceExecutionCtx inputData)
	{
		setInstanceAsRunning(inputData.instanceId());
		return instanceExecutor.execSync(inputData);
	}

	private void setInstanceAsRunning(final UUID instanceId)
	{
		final AgentInstanceEntity instance = instanceService.getById(instanceId);
		throwIfNotStartable(instance.getState());
		instanceService.changeState(instance, AgentInstanceState.RUNNING);
	}

	private void throwIfNotStartable(final AgentInstanceState currentState)
	{
		if (currentState != AgentInstanceState.NEW && currentState != AgentInstanceState.STOP)
		{
			throw new AgentInstanceInvalidStateException("Agent instance is not in a startable state (NEW or STOP). Current state: " + currentState);
		}
	}


}
