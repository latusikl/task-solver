package pl.latusikl.tasksolver.agent.exception;

import java.util.UUID;

public class AgentInstanceNotFoundException extends RuntimeException
{
	public AgentInstanceNotFoundException(final UUID instanceId)
	{
		super("Agent instance not found: " + instanceId);
	}

	public AgentInstanceNotFoundException(final String message)
	{
		super(message);
	}
}
