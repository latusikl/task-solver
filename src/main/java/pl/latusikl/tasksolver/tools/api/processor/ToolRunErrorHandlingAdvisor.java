package pl.latusikl.tasksolver.tools.api.processor;

import static pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool.TOOL_RUN_METHOD;

import java.util.Optional;

import org.aopalliance.aop.Advice;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.support.NameMatchMethodPointcut;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.tools.api.exception.ToolParamsValidationException;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@Slf4j
class ToolRunErrorHandlingAdvisor implements PointcutAdvisor
{
	@Override
	public Pointcut getPointcut()
	{
		final var namePointcut = new NameMatchMethodPointcut();
		namePointcut.setMappedName(TOOL_RUN_METHOD);
		return namePointcut;
	}

	@Override
	public Advice getAdvice()
	{
		return (MethodInterceptor) invocation ->
		{
			try
			{
				return invocation.proceed();
			}
			catch (final ToolParamsValidationException e)
			{
				log.error("Tool parameter validation error: {}", e.getMessage());
				return errorResponse(invocation.getArguments(), e.getMessage());
			}
			catch (final HttpClientErrorException e)
			{
				log.error("Client-side error while calling external API from tool - Status: {}, Body: {}", e.getStatusCode(), e.getResponseBodyAsString());
				return errorResponse(invocation.getArguments(),
						"Client-side error while calling external API from tool: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
			}
			catch (final HttpServerErrorException e)
			{
				log.error("Server-side error while calling external API from tool - Status: {}, Body: {}", e.getStatusCode(), e.getResponseBodyAsString());
				return errorResponse(invocation.getArguments(),
						"Server-side error while calling external API from tool: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
			}
			catch (final Exception e)
			{
				log.error("Unexpected error in tool execution", e);
				return errorResponse(invocation.getArguments(), "Tool execution error: " + e.getMessage());
			}
		};
	}

	private ToolCallResponse errorResponse(final Object[] args, final String message)
	{
		return getToolCallContext(args)
				.map(ctx -> ToolCallResponse.proceed(ToolResponse.err(message), ctx))
				.orElse(new ToolCallResponse(ToolResponse.err(message), null, AgentLoopState.TOOL_CONTINUE));
	}

	private Optional<ToolCallContext> getToolCallContext(final Object[] args)
	{
		if (args.length > 1 && args[1] instanceof final ToolCallContext ctx)
		{
			return Optional.of(ctx);
		}
		return Optional.empty();
	}
}
