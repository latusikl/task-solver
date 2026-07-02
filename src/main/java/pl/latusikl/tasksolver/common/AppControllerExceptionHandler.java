package pl.latusikl.tasksolver.common;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceInvalidStateException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceNotFoundException;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.common.dto.FieldError;
import pl.latusikl.tasksolver.plan.exception.PlanNotFoundException;
import pl.latusikl.tasksolver.sse.exception.EmitterAlreadyExistsException;
import pl.latusikl.tasksolver.sse.exception.EmitterNotFoundException;
import pl.latusikl.tasksolver.stats.exception.TokenStatisticsNotFoundException;
import pl.latusikl.tasksolver.tools.api.exception.ToolNotFoundException;
import pl.latusikl.tasksolver.workflow.exception.SessionNotFoundException;
import pl.latusikl.tasksolver.workflow.exception.WorkflowRequestException;

@Slf4j
@RestControllerAdvice
public class AppControllerExceptionHandler
{

	public static final String FIELD_ERRORS_PROP = "fieldErrors";

	@ExceptionHandler(WorkflowRequestException.class)
	public ErrorResponse handleEmitterAlreadyExists(final WorkflowRequestException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(AsyncRequestTimeoutException.class)
	public void handleAsyncRequestTimeout(final AsyncRequestTimeoutException ex)
	{
		// SSE: the response is already committed in SseEmitter.onTimeout, so we just log and return void (no body, default 200 status).
		log.warn("Request processing timed out: {}", ex.getMessage());
	}

	@ExceptionHandler(AsyncRequestNotUsableException.class)
	public void handleAsyncRequestTimeout(final AsyncRequestNotUsableException ex)
	{
		// SSE: the response is already committed in SseEmitter.onTimeout, so we just log and return void (no body, default 200 status).
		log.warn("Request processing timed out: {}", ex.getMessage());
	}

	@ExceptionHandler(EmitterAlreadyExistsException.class)
	public ErrorResponse handleEmitterAlreadyExists(final EmitterAlreadyExistsException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(EmitterNotFoundException.class)
	public ErrorResponse handleEmitterNotFound(final EmitterNotFoundException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(AgentNotFoundException.class)
	public ErrorResponse handleAgentNotFound(final AgentNotFoundException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(AgentInstanceNotFoundException.class)
	public ErrorResponse handleAgentInstanceNotFound(final AgentInstanceNotFoundException ex,
	                                                 final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(AgentInstanceInvalidStateException.class)
	public ErrorResponse handleAgentInstanceNotFound(final AgentInstanceInvalidStateException ex,
	                                                 final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}


	@ExceptionHandler(AgentDefinitionInvalidException.class)
	public ErrorResponse handleInvalidAgentDefinition(final AgentDefinitionInvalidException ex,
	                                                  final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(SessionNotFoundException.class)
	public ErrorResponse handleSessionNotFound(final SessionNotFoundException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(PlanNotFoundException.class)
	public ErrorResponse handlePlanNotFound(final PlanNotFoundException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(TokenStatisticsNotFoundException.class)
	public ErrorResponse handleTokenStatisticsNotFound(final TokenStatisticsNotFoundException ex,
	                                                   final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(ToolNotFoundException.class)
	public ErrorResponse handleToolNotFound(final ToolNotFoundException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ErrorResponse handleIllegalArgument(final IllegalArgumentException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(IllegalStateException.class)
	public ErrorResponse handleIllegalState(final IllegalStateException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ErrorResponse handleMessageNotReadable(final HttpMessageNotReadableException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ErrorResponse handleConstraintViolation(final ConstraintViolationException ex, final HttpServletRequest request)
	{
		return createErrorResponse(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ErrorResponse handleValidationErrors(final MethodArgumentNotValidException ex,
	                                            final HttpServletRequest request)
	{
		final List<FieldError> fieldErrors = ex.getBindingResult()
		                                       .getFieldErrors()
		                                       .stream()
		                                       .map(error -> FieldError.builder()
		                                                               .field(error.getField())
		                                                               .message(error.getDefaultMessage())
		                                                               .rejectedValue(error.getRejectedValue())
		                                                               .build())
		                                       .toList();

		return ErrorResponse.builder(ex, HttpStatus.BAD_REQUEST, "Validation failed for " + fieldErrors.size() + " field(s)")
		                    .instance(URI.create(request.getRequestURI()))
		                    .property(FIELD_ERRORS_PROP, fieldErrors)
		                    .build();
	}

	@ExceptionHandler(Exception.class)
	public ErrorResponse handleGenericException(final Exception ex, final HttpServletRequest request)
	{
		log.error("Unhandled generic exception!", ex);
		return createErrorResponse(ex, HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred",
				request.getRequestURI());
	}

	private ErrorResponse createErrorResponse(final Exception ex, final HttpStatus status,
	                                          final String detail, final String path)
	{
		return ErrorResponse.builder(ex, status, detail)
		                    .instance(URI.create(path))
		                    .build();
	}
}
