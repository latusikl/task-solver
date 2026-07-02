package pl.latusikl.tasksolver.multimodal;

public class MultimodalServiceException extends RuntimeException
{
	public MultimodalServiceException(final String message)
	{
		super(message);
	}

	public MultimodalServiceException(final String message, final Throwable cause)
	{
		super(message, cause);
	}
}
