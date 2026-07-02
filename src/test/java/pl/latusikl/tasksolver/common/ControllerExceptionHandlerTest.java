package pl.latusikl.tasksolver.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;

import jakarta.servlet.http.HttpServletRequest;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceNotFoundException;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.common.dto.FieldError;
import pl.latusikl.tasksolver.sse.exception.EmitterAlreadyExistsException;
import pl.latusikl.tasksolver.sse.exception.EmitterNotFoundException;
import pl.latusikl.tasksolver.stats.exception.TokenStatisticsNotFoundException;
import pl.latusikl.tasksolver.workflow.exception.SessionNotFoundException;

class ControllerExceptionHandlerTest
{
	private AppControllerExceptionHandler exceptionHandler;
	private HttpServletRequest request;

	@BeforeEach
	void setUp()
	{
		exceptionHandler = new AppControllerExceptionHandler();
		request = mock(HttpServletRequest.class);
		when(request.getRequestURI()).thenReturn("/api/test");
	}

	@Test
	void shouldHandleAgentNotFoundException()
	{
		// given
		final String agentName = "test-agent";
		final AgentNotFoundException exception = new AgentNotFoundException(agentName);

		// when
		final ErrorResponse response = exceptionHandler.handleAgentNotFound(exception, request);

		// then
		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertEquals(404, response.getBody().getStatus());
		assertEquals("Not Found", response.getBody().getTitle());
		assertEquals("Agent not found: " + agentName, response.getBody().getDetail());
		assertEquals("/api/test", response.getBody().getInstance().getPath());
	}

	@Test
	void shouldHandleAgentInstanceNotFoundException()
	{
		// given
		final UUID instanceId = UUID.randomUUID();
		final AgentInstanceNotFoundException exception = new AgentInstanceNotFoundException(instanceId);

		// when
		final ErrorResponse response = exceptionHandler.handleAgentInstanceNotFound(exception, request);

		// then
		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertEquals(404, response.getBody().getStatus());
	}

	@Test
	void shouldHandleInvalidAgentDefinitionException()
	{
		// given
		final AgentDefinitionInvalidException exception = new AgentDefinitionInvalidException(
				"Unknown tools: [invalid-tool]");

		// when
		final ErrorResponse response = exceptionHandler.handleInvalidAgentDefinition(exception, request);

		// then
		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(400, response.getBody().getStatus());
	}

	@Test
	void shouldHandleIllegalArgumentException()
	{
		// given
		final IllegalArgumentException exception = new IllegalArgumentException("Invalid UUID format");

		// when
		final ErrorResponse response = exceptionHandler.handleIllegalArgument(exception, request);

		// then
		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(400, response.getBody().getStatus());
	}

	@Test
	void shouldHandleIllegalStateException()
	{
		// given
		final IllegalStateException exception = new IllegalStateException("Cannot start instance in FAILED state");

		// when
		final ErrorResponse response = exceptionHandler.handleIllegalState(exception, request);

		// then
		assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
		assertEquals(409, response.getBody().getStatus());
	}

	@Test
	void shouldHandleValidationErrors()
	{
		// given
		final BindingResult bindingResult = mock(BindingResult.class);
		final org.springframework.validation.FieldError fieldError = new org.springframework.validation.FieldError(
				"agentDefinition", "name", null, false, null, null, "Agent name must not be blank");
		when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));
		when(bindingResult.getErrorCount()).thenReturn(1);

		final MethodParameter methodParameter = mock(MethodParameter.class);
		when(methodParameter.getParameterIndex()).thenReturn(0);
		when(methodParameter.getExecutable()).thenReturn(Object.class.getMethods()[0]);
		final MethodArgumentNotValidException exception = new MethodArgumentNotValidException(methodParameter, bindingResult);

		// when
		final ErrorResponse response = exceptionHandler.handleValidationErrors(exception, request);

		// then
		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(400, response.getBody().getStatus());

		assertNotNull(response.getBody().getProperties());
		@SuppressWarnings("unchecked") final List<FieldError> fieldErrors = (List<FieldError>) response.getBody()
		                                                                                               .getProperties()
		                                                                                               .get(AppControllerExceptionHandler.FIELD_ERRORS_PROP);
		assertNotNull(fieldErrors);
		assertEquals(1, fieldErrors.size());
		assertEquals("name", fieldErrors.get(0).field());
	}

	@Test
	void shouldHandleGenericException()
	{
		// given
		final Exception exception = new RuntimeException("Unexpected error");

		// when
		final ErrorResponse response = exceptionHandler.handleGenericException(exception, request);

		// then
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
		assertEquals(500, response.getBody().getStatus());
		assertEquals("An unexpected error occurred", response.getBody().getDetail());
	}

	@Test
	void shouldHandleSessionNotFoundException()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final SessionNotFoundException exception = new SessionNotFoundException("Session not found: " + sessionId);

		// when
		final ErrorResponse response = exceptionHandler.handleSessionNotFound(exception, request);

		// then
		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertEquals(404, response.getBody().getStatus());
	}

	@Test
	void shouldHandleTokenStatisticsNotFoundException()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final TokenStatisticsNotFoundException exception = new TokenStatisticsNotFoundException(
				"Statistics not found for session: " + sessionId);

		// when
		final ErrorResponse response = exceptionHandler.handleTokenStatisticsNotFound(exception, request);

		// then
		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertEquals(404, response.getBody().getStatus());
	}

	@Test
	void shouldHandleAsyncRequestTimeout_returnsVoidWithoutThrowing()
	{
		final org.springframework.web.context.request.async.AsyncRequestTimeoutException exception =
				new org.springframework.web.context.request.async.AsyncRequestTimeoutException();

		// no-op handler: just ensure it doesn't throw
		exceptionHandler.handleAsyncRequestTimeout(exception);
	}

	@Test
	void shouldHandleEmitterAlreadyExists_returnsConflict()
	{
		final EmitterAlreadyExistsException exception = new EmitterAlreadyExistsException("Emitter already exists");

		final ErrorResponse response = exceptionHandler.handleEmitterAlreadyExists(exception, request);

		assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
		assertEquals(409, response.getBody().getStatus());
		assertEquals("Emitter already exists", response.getBody().getDetail());
	}

	@Test
	void shouldHandleEmitterNotFound_returnsNotFound()
	{
		final EmitterNotFoundException exception = new EmitterNotFoundException("No emitter");

		final ErrorResponse response = exceptionHandler.handleEmitterNotFound(exception, request);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertEquals(404, response.getBody().getStatus());
	}
}
