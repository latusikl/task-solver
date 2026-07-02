package pl.latusikl.tasksolver.scripting;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.event.Level;

class SanitizingScriptLogOutputStreamTest
{
	private static final int TEST_LOG_LIMIT = 10;
	private static final String TEST_LOG_PREFIX = "test-prefix";
	private List<String> captured;
	private SanitizingLogOutputStream subject;

	@BeforeEach
	void setUp()
	{
		captured = new ArrayList<>();
		subject = new TestSanitizingLogOutputStream(TEST_LOG_PREFIX, TEST_LOG_LIMIT, Level.INFO);
	}

	@Test
	void shouldLogLineWhenNewlineReceived() throws IOException
	{
		// given
		final String line = "hello\n";

		// when
		for (final char c : line.toCharArray())
		{
			subject.write(c);
		}

		// then
		assertThat(captured).hasSize(1);
		assertThat(captured.getFirst()).contains("hello");
	}

	@Test
	void shouldNotLogWhenNoNewlineAndNotFlushed() throws IOException
	{
		// given
		final String text = "hello";

		// when
		for (final char c : text.toCharArray())
		{
			subject.write(c);
		}

		// then
		assertThat(captured).isEmpty();
	}

	@Test
	void shouldFlushRemainingBufferOnClose() throws IOException
	{
		// given
		final String text = "hello";
		for (final char c : text.toCharArray())
		{
			subject.write(c);
		}

		// when
		subject.close();

		// then
		assertThat(captured).hasSize(1);
		assertThat(captured.getFirst()).contains("hello");
	}

	@Test
	void shouldFlushRemainingBufferOnExplicitFlush() throws IOException
	{
		// given
		final String text = "hello";
		for (final char c : text.toCharArray())
		{
			subject.write(c);
		}

		// when
		subject.flush();

		// then
		assertThat(captured).hasSize(1);
		assertThat(captured.getFirst()).contains("hello");
	}

	@Test
	void shouldNotLogEmptyLineWhenFlushCalledOnEmptyBuffer()
	{
		// when
		subject.flush();

		// then
		assertThat(captured).isEmpty();
	}

	@Test
	void shouldFlushAndLogWhenStreamLimitReachAndGatherToNextLog() throws IOException
	{
		// given
		final String lineExceedingLimit = "hello-this-is-test\n";

		// when
		for (final char c : lineExceedingLimit.toCharArray())
		{
			subject.write(c);
		}

		// then
		assertThat(captured).hasSize(2);
		assertThat(captured.getFirst()).endsWith(SanitizingLogOutputStream.TRUNCATED_SUFFIX);
		assertThat(captured.get(1)).endsWith("is-test");
	}

	@Test
	void shouldIncludePrefixInLogOutput() throws IOException
	{
		// given
		final String lineExceedingLimit = "hello\n";

		// when
		for (final char c : lineExceedingLimit.toCharArray())
		{
			subject.write(c);
		}

		// then
		assertThat(captured).hasSize(1)
		                    .containsExactly("[%s] %s".formatted(TEST_LOG_PREFIX, "hello"));
	}

	@Test
	void shouldHandleMultipleLinesSequentially() throws IOException
	{
		// when
		for (final char c : "line1\nline2\n".toCharArray())
		{
			subject.write(c);
		}

		// then
		assertThat(captured).hasSize(2);
		assertThat(captured.getFirst()).contains("line1");
		assertThat(captured.get(1)).contains("line2");
	}

	class TestSanitizingLogOutputStream extends SanitizingLogOutputStream
	{
		public TestSanitizingLogOutputStream(final String logPrefix, final int customBufferSize, final Level logLevel)
		{
			super(logPrefix, customBufferSize, logLevel);
		}

		@Override
		protected void sendToLogs(final String sanitizedContent)
		{
			captured.add(sanitizedContent);
		}
	}
}
