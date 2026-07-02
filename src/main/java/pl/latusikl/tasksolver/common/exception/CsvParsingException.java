package pl.latusikl.tasksolver.common.exception;

public class CsvParsingException extends RuntimeException
{
	public CsvParsingException(final String message, final Throwable cause)
	{
		super(message, cause);
	}
}
