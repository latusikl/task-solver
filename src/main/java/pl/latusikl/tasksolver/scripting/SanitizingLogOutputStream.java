package pl.latusikl.tasksolver.scripting;

import java.io.IOException;
import java.io.OutputStream;

import org.owasp.encoder.Encode;
import org.slf4j.event.Level;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SanitizingLogOutputStream extends OutputStream
{
	private static final int DEFAULT_SIZE_LIMIT = 8192;
	private static final char NEW_LINE = '\n';
	static final String TRUNCATED_SUFFIX = "...[TRUNCATED]";

	private final int bufferSizeLimit;
	private final StringBuilder stringBuilder;
	private final String logPrefix;
	private final Level logLevel;

	public SanitizingLogOutputStream(final String logPrefix)
	{
		this(logPrefix, DEFAULT_SIZE_LIMIT, Level.INFO);
	}

	public SanitizingLogOutputStream(final String logPrefix, final int customBufferSize, final Level logLevel)
	{
		this.stringBuilder = new StringBuilder();
		this.logPrefix = logPrefix;
		this.bufferSizeLimit = customBufferSize;
		this.logLevel = logLevel;
	}

	@Override
	public void write(final int ch) throws IOException
	{
		if (ch == NEW_LINE)
		{
			flush();
		}
		else
		{
			if (stringBuilder.length() < bufferSizeLimit)
			{
				stringBuilder.append((char) ch);
			}
			else
			{
				stringBuilder.append(TRUNCATED_SUFFIX);
				flush();
			}
		}
	}

	@Override
	public void flush()
	{
		if (!stringBuilder.isEmpty())
		{
			final String sanitizedContent = Encode.forJava(stringBuilder.toString());
			onSanitizedLine(sanitizedContent);
			sendToLogs("[%s] %s".formatted(logPrefix, sanitizedContent));
			stringBuilder.setLength(0);
		}
	}

	@Override
	public void close() throws IOException
	{
		flush();
		super.close();
	}

	protected void sendToLogs(final String sanitizedContent)
	{
		log.atLevel(logLevel).log(sanitizedContent);
	}

	protected void onSanitizedLine(final String sanitizedLine)
	{
		// no-op hook for subclasses to capture sanitized output
	}
}
