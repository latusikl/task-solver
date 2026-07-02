package pl.latusikl.tasksolver.scripting;

import lombok.Getter;

@Getter
public class ScriptingException extends RuntimeException
{
	private static final String EMPTY = "";
	private final String capturedStdout;
	private final String capturedStderr;
	private final boolean stdoutTruncated;
	private final boolean stderrTruncated;

	public ScriptingException(final String message, final Throwable cause)
	{
		this(message, cause, EMPTY, EMPTY, false, false);
	}

	public ScriptingException(final String message,
	                          final Throwable cause,
	                          final String capturedStdout,
	                          final String capturedStderr,
	                          final boolean stdoutTruncated,
	                          final boolean stderrTruncated)
	{
		super(message, cause);
		this.capturedStdout = capturedStdout;
		this.capturedStderr = capturedStderr;
		this.stdoutTruncated = stdoutTruncated;
		this.stderrTruncated = stderrTruncated;
	}
}
