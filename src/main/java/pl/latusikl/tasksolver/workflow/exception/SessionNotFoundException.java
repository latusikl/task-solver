package pl.latusikl.tasksolver.workflow.exception;

import java.util.UUID;

public class SessionNotFoundException extends RuntimeException
{
	public SessionNotFoundException(final UUID sessionId)
	{
		super("Session not found: " + sessionId);
	}

	public SessionNotFoundException(final String message)
	{
		super(message);
	}
}
