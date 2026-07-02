package pl.latusikl.tasksolver.agent.exception;

public class AgentDefinitionInvalidException extends RuntimeException
{
	public AgentDefinitionInvalidException(final String message)
	{
		super(message);
	}

	public AgentDefinitionInvalidException(final String message, final Throwable cause)
	{
		super(message, cause);
	}
}
