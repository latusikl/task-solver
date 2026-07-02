package pl.latusikl.tasksolver.scripting;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.event.Level;

class CapturingSanitizingLogOutputStreamTest
{
	private static final int PER_LINE_LIMIT = 100;
	private static final int CAPTURE_LIMIT = 20;
	private static final String TEST_LOG_PREFIX = "test-prefix";

	private List<String> loggedLines;
	private TestCapturingStream subject;

	@BeforeEach
	void setUp()
	{
		loggedLines = new ArrayList<>();
		subject = new TestCapturingStream(TEST_LOG_PREFIX, PER_LINE_LIMIT, Level.INFO, CAPTURE_LIMIT);
	}

	@Test
	void shouldCaptureSingleLineWhenNewlineWritten() throws IOException
	{
		//given
		final String line = "hello\n";

		//when
		writeAll(line);

		//then
		assertThat(subject.getCaptured()).isEqualTo("hello");
		assertThat(subject.isTruncated()).isFalse();
	}

	@Test
	void shouldStillCallParentLogPathWhenCapturing() throws IOException
	{
		//given
		final String line = "hello\n";

		//when
		writeAll(line);

		//then
		assertThat(loggedLines).hasSize(1);
		assertThat(loggedLines.getFirst()).contains("hello");
		assertThat(subject.getCaptured()).isEqualTo("hello");
	}

	@Test
	void shouldStopCapturingAndAppendTruncationMarkerWhenCapReached() throws IOException
	{
		//given
		final String firstLine = "abcdefghij\n"; // 10 chars captured
		final String secondLine = "klmnopqrstuvwxyz\n"; // would push past 20-char cap

		//when
		writeAll(firstLine);
		writeAll(secondLine);

		//then
		assertThat(subject.isTruncated()).isTrue();
		assertThat(subject.getCaptured()).endsWith(SanitizingLogOutputStream.TRUNCATED_SUFFIX);
		assertThat(subject.getCaptured()).startsWith("abcdefghij\n");
	}

	@Test
	void shouldNotForwardAdditionalLinesToCaptureAfterTruncation() throws IOException
	{
		//given
		writeAll("abcdefghijklmnopqrstuvwxyz\n"); // immediately exceeds cap

		final String capturedAfterTruncation = subject.getCaptured();

		//when
		writeAll("ignored\n");

		//then
		assertThat(subject.getCaptured()).isEqualTo(capturedAfterTruncation);
	}

	@Test
	void shouldNotTruncateLogsWhenCaptureCapReached() throws IOException
	{
		//given
		writeAll("abcdefghijklmnopqrstuvwxyz\n"); // exceeds capture cap on flush

		//when
		writeAll("second-line\n");

		//then
		assertThat(loggedLines).hasSize(2);
		assertThat(loggedLines.get(0)).contains("abcdefghijklmnopqrstuvwxyz");
		assertThat(loggedLines.get(1)).contains("second-line");
	}

	@Test
	void shouldFlushPartialBufferOnFlush() throws IOException
	{
		//given
		writeAll("partial");

		//when
		subject.flush();

		//then
		assertThat(subject.getCaptured()).isEqualTo("partial");
	}

	@Test
	void shouldHandleMultipleLinesInCaptureBuffer() throws IOException
	{
		//given
		final String input = "line1\nline2\n";

		//when
		writeAll(input);

		//then
		assertThat(subject.getCaptured()).isEqualTo("line1\nline2");
		assertThat(subject.isTruncated()).isFalse();
	}

	private void writeAll(final String text) throws IOException
	{
		for (final char ch : text.toCharArray())
		{
			subject.write(ch);
		}
	}

	class TestCapturingStream extends CapturingSanitizingLogOutputStream
	{
		TestCapturingStream(final String logPrefix, final int perLineBufferLimit, final Level logLevel, final int captureCharLimit)
		{
			super(logPrefix, perLineBufferLimit, logLevel, captureCharLimit);
		}

		@Override
		protected void sendToLogs(final String sanitizedContent)
		{
			loggedLines.add(sanitizedContent);
		}
	}
}
