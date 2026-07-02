package pl.latusikl.tasksolver.scripting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.util.stream.Stream;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig
@Import({ ScriptEngine.class, JsScriptService.class })
class JsScriptServiceTest
{
	@Autowired
	private JsScriptService subject;

	private static Stream<Arguments> testScriptAndOutputContent()
	{
		return Stream.of(
				Arguments.of("return 'hello';", "hello"),
				Arguments.of("return 42;", "42"),
				Arguments.of("return true;", "true"),
				Arguments.of("let x = 1;", null),
				Arguments.of("return null;", null),
				Arguments.of("return {a: 1};", "{\"a\":1}"),
				Arguments.of("return [1, 2, 3];", "[1,2,3]"),
				Arguments.of("return {a: 1, b: [1, 2], c: {d: 'test'}};", "{\"a\":1,\"b\":[1,2],\"c\":{\"d\":\"test\"}}"),
				Arguments.of("let x = 1; let y = 2; return x + y;", "3")
		);
	}

	@MethodSource("testScriptAndOutputContent")
	@ParameterizedTest
	void shouldCorrectlyEvaluateScriptAndReturnStringifiedOutput(final String script, final String expectedOutput)
	{
		//given
		final String scriptId = UUID.randomUUID().toString();

		//when
		final String output = subject.run(script, scriptId).result().orElse(null);

		//then
		assertThat(output).isEqualTo(expectedOutput);
	}

	@Test
	void shouldCaptureStdoutWhenScriptUsesPrint()
	{
		//given
		final String script = "print('hello-out'); return 1;";

		//when
		final ScriptExecutionResult result = subject.run(script, "stdout-test");

		//then
		assertThat(result.result()).contains("1");
		assertThat(result.stdout()).contains("hello-out");
		assertThat(result.stderr()).isEmpty();
		assertThat(result.stdoutTruncated()).isFalse();
		assertThat(result.stderrTruncated()).isFalse();
	}

	@Test
	void shouldCaptureStderrWhenScriptUsesPrintErr()
	{
		//given
		final String script = "printErr('boom-err'); return 1;";

		//when
		final ScriptExecutionResult result = subject.run(script, "stderr-test");

		//then
		assertThat(result.stderr()).contains("boom-err");
		assertThat(result.stderrTruncated()).isFalse();
	}

	@Test
	void shouldTruncateStdoutWhenLimitExceeded()
	{
		//given
		final String script = "print('x'.repeat(5000)); return 1;";

		//when
		final ScriptExecutionResult result = subject.run(script, "stdout-trunc");

		//then
		assertThat(result.stdoutTruncated()).isTrue();
		assertThat(result.stdout()).endsWith(SanitizingLogOutputStream.TRUNCATED_SUFFIX);
		assertThat(result.stdout().length()).isLessThanOrEqualTo(
				CapturingSanitizingLogOutputStream.DEFAULT_CAPTURE_CHAR_LIMIT + SanitizingLogOutputStream.TRUNCATED_SUFFIX.length());
	}

	@Test
	void shouldNotTruncateStderrWhenStdoutTruncated()
	{
		//given
		final String script = """
				print('x'.repeat(5000));
				printErr('only-err');
				return 1;
				""";

		//when
		final ScriptExecutionResult result = subject.run(script, "independent-caps");

		//then
		assertThat(result.stdoutTruncated()).isTrue();
		assertThat(result.stderrTruncated()).isFalse();
		assertThat(result.stderr()).contains("only-err");
	}

	@Test
	void shouldStillReturnResultValueAfterStdoutTruncation()
	{
		//given
		final String script = """
				print('x'.repeat(5000));
				return 'done';
				""";

		//when
		final ScriptExecutionResult result = subject.run(script, "result-after-trunc");

		//then
		assertThat(result.stdoutTruncated()).isTrue();
		assertThat(result.result()).contains("done");
	}

	@Test
	void shouldRetainCapturedOutputOnScriptingException()
	{
		//given
		final String script = "print('before-throw'); throw new Error('boom');";

		//when / then
		assertThatThrownBy(() -> subject.run(script, "captured-on-throw"))
				.isInstanceOf(ScriptingException.class)
				.asInstanceOf(InstanceOfAssertFactories.type(ScriptingException.class))
				.satisfies(e -> {
					assertThat(e.getCapturedStdout()).contains("before-throw");
					assertThat(e.getCapturedStderr()).isEmpty();
					assertThat(e.isStdoutTruncated()).isFalse();
					assertThat(e.isStderrTruncated()).isFalse();
				});
	}

	@Test
	void shouldThrowScriptingExceptionWhenScriptThrows()
	{
		// given
		final String script = "throw new Error('boom');";

		// when / then
		assertThatThrownBy(() -> subject.run(script, "test"))
				.isInstanceOf(ScriptingException.class)
				.hasMessageContaining("threw an exception");
	}

	@Test
	void shouldThrowScriptingExceptionWhenScriptThrowsWithGuestObject()
	{
		// given
		final String script = "throw {code: 42};";

		// when / then
		assertThatThrownBy(() -> subject.run(script, "test"))
				.isInstanceOf(ScriptingException.class)
				.hasMessageContaining("threw an exception");
	}

	@Test
	void shouldThrowScriptingExceptionWhenSyntaxError()
	{
		// given
		final String script = "{{{";

		// when / then
		assertThatThrownBy(() -> subject.run(script, "test"))
				.isInstanceOf(ScriptingException.class)
				.hasMessageContaining("syntax error");
	}

	@Test
	void shouldThrowScriptingExceptionWhenStatementLimitExceeded()
	{
		// given
		final String script = "while(true) {}";

		// when / then
		assertThatThrownBy(() -> subject.run(script, "test"))
				.isInstanceOf(ScriptingException.class)
				.hasMessageContaining("resource limits");
	}
}
