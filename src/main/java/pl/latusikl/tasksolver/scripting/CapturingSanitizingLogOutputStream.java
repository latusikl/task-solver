package pl.latusikl.tasksolver.scripting;

import org.slf4j.event.Level;

import lombok.Getter;

public class CapturingSanitizingLogOutputStream extends SanitizingLogOutputStream
{
	static final int DEFAULT_CAPTURE_CHAR_LIMIT = 4096;
	private static final char NEW_LINE = '\n';

	private final int captureCharLimit;
	private final StringBuilder captured = new StringBuilder();

	@Getter
	private boolean truncated;

	public CapturingSanitizingLogOutputStream(final String logPrefix)
	{
		super(logPrefix);
		this.captureCharLimit = DEFAULT_CAPTURE_CHAR_LIMIT;
	}

	public CapturingSanitizingLogOutputStream(final String logPrefix, final int perLineBufferLimit, final Level logLevel, final int captureCharLimit)
	{
		super(logPrefix, perLineBufferLimit, logLevel);
		this.captureCharLimit = captureCharLimit;
	}

	@Override
	protected void onSanitizedLine(final String sanitizedLine)
	{
		appendToCapture(sanitizedLine);
	}

	public String getCaptured()
	{
		return captured.toString();
	}

	private void appendToCapture(final String line)
	{
		if (truncated)
		{
			return;
		}
		final int separatorLength = captured.isEmpty() ? 0 : 1;
		final int projectedLength = captured.length() + separatorLength + line.length();
		if (projectedLength <= captureCharLimit)
		{
			if (separatorLength == 1)
			{
				captured.append(NEW_LINE);
			}
			captured.append(line);
			return;
		}

		final int remaining = captureCharLimit - captured.length() - separatorLength;
		if (remaining > 0)
		{
			if (separatorLength == 1)
			{
				captured.append(NEW_LINE);
			}
			captured.append(line, 0, remaining);
		}
		captured.append(TRUNCATED_SUFFIX);
		truncated = true;
	}
}
