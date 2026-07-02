package pl.latusikl.tasksolver.tools.api.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import pl.latusikl.tasksolver.tools.api.exception.ToolParamsValidationException;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

class ToolRunErrorHandlingAdvisorTest
{
	private MethodInterceptor interceptor;
	private MethodInvocation invocation;

	@BeforeEach
	void setUp()
	{
		final ToolRunErrorHandlingAdvisor advisor = new ToolRunErrorHandlingAdvisor();
		interceptor = (MethodInterceptor) advisor.getAdvice();
		invocation = mock(MethodInvocation.class);
		when(invocation.getArguments()).thenReturn(new Object[0]);
	}

	@Test
	void shouldReturnSuccessfulResponse_whenInvocationProceedsNormally() throws Throwable
	{
		final ToolCallResponse expected = new ToolCallResponse(
				ToolResponse.ok("done"), null, pl.latusikl.tasksolver.agent.model.AgentLoopState.TOOL_CONTINUE);
		when(invocation.proceed()).thenReturn(expected);

		final Object result = interceptor.invoke(invocation);

		assertThat(result).isSameAs(expected);
	}

	@Test
	void shouldReturnClientErrorResponse_whenHttpClientErrorExceptionThrown() throws Throwable
	{
		final HttpClientErrorException ex = HttpClientErrorException.create(
				HttpStatus.BAD_REQUEST, "Bad Request", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
		when(invocation.proceed()).thenThrow(ex);

		final ToolCallResponse result = (ToolCallResponse) interceptor.invoke(invocation);

		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).contains("Client-side error while calling external API from tool");
		assertThat(result.response().error()).contains("400");
	}

	@Test
	void shouldReturnServerErrorResponse_whenHttpServerErrorExceptionThrown() throws Throwable
	{
		final HttpServerErrorException ex = HttpServerErrorException.create(
				HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", HttpHeaders.EMPTY, new byte[0],
				StandardCharsets.UTF_8);
		when(invocation.proceed()).thenThrow(ex);

		final ToolCallResponse result = (ToolCallResponse) interceptor.invoke(invocation);

		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).contains("Server-side error while calling external API from tool");
		assertThat(result.response().error()).contains("500");
	}

	@Test
	void shouldReturnGenericErrorResponse_whenOtherExceptionThrown() throws Throwable
	{
		when(invocation.proceed()).thenThrow(new RuntimeException("boom"));

		final ToolCallResponse result = (ToolCallResponse) interceptor.invoke(invocation);

		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).isEqualTo("Tool execution error: boom");
	}

	@Test
	void shouldReturnValidationError_whenToolParamsValidationExceptionThrown() throws Throwable
	{
		when(invocation.proceed()).thenThrow(new ToolParamsValidationException("invalid param"));

		final ToolCallResponse result = (ToolCallResponse) interceptor.invoke(invocation);

		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).isEqualTo("invalid param");
	}
}
