package pl.latusikl.tasksolver.agent.exception;

import java.util.UUID;

public class AgentNotFoundException extends RuntimeException
{
	public AgentNotFoundException(final String agentName)
	{
		super("Agent not found: " + agentName);
	}

	public AgentNotFoundException(final UUID agentName)
	{
		super("Agent not found: " + agentName);
	}
}
