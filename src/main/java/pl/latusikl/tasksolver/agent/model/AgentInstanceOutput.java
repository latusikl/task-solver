package pl.latusikl.tasksolver.agent.model;

import java.util.UUID;

public record AgentInstanceOutput(UUID sessionId, UUID agentInstanceId, String message, Object data, AgentLoopState executionState)
{
	public AgentInstanceOutput(final UUID sessionId, final UUID agentInstanceId, final String message, final AgentLoopState executionState)
	{
		this(sessionId, agentInstanceId, message, null, executionState);
	}
}
