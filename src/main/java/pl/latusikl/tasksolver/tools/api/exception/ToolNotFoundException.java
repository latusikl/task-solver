package pl.latusikl.tasksolver.tools.api.exception;

public class ToolNotFoundException extends RuntimeException
{
	public ToolNotFoundException(final String toolName)
	{
		super("Tool not found: " + toolName);
	}
}
