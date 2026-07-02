package pl.latusikl.tasksolver.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.common.service.TokenCounter;

class TokenCounterTest
{
	private TokenCounter tokenCounter;

	@BeforeEach
	void setUp()
	{
		tokenCounter = new TokenCounter();
		tokenCounter.loadEncodings();
	}

	@Test
	void shouldReturnPositiveCountWhenStringIsNonEmpty()
	{
		// given
		final String input = "Hello world";

		// when
		final int count = tokenCounter.countTokens(input);

		// then
		assertThat(count).isPositive();
	}

	@Test
	void shouldReturnZeroWhenStringIsEmpty()
	{
		// given
		final String input = "";

		// when
		final int count = tokenCounter.countTokens(input);

		// then
		assertThat(count).isZero();
	}

	@Test
	void shouldReturnSumOfTokensForListOfStrings()
	{
		// given
		final List<String> inputs = List.of("Hello", "world");

		// when
		final int total = tokenCounter.countTokens(inputs);

		// then
		final int expected = tokenCounter.countTokens("Hello") + tokenCounter.countTokens("world");
		assertThat(total).isEqualTo(expected);
	}

	@Test
	void shouldReturnZeroWhenListIsEmpty()
	{
		// given
		final List<String> inputs = List.of();

		// when
		final int count = tokenCounter.countTokens(inputs);

		// then
		assertThat(count).isZero();
	}

	@Test
	void shouldHandleNullStringGracefully()
	{
		// given
		final String input = null;

		// when
		final int count = tokenCounter.countTokens(input);

		// then — jtokkit does not throw for null input; result is defined (typically 0)
		assertThat(count).isNotNegative();
	}
}
