package pl.latusikl.tasksolver.tools.impl.common;

import java.time.Duration;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@Slf4j
@FunctionTool(
		name = "wait-tool",
		summary = "Wait the specified amount of time",
		description = """
				Allows to wait the given amount of seconds.
				Resumes the conversation after the wait time is over.
				Use this tool when you need to wait for some action to complete before proceeding with next steps.
				"""
		, paramsClass = WaitTool.Params.class
)
public class WaitTool implements AnnotationDrivenTool<WaitTool.Params>
{
	public static class Params
	{
		@Min(value = 1, message = "Wait time must be at least 1 second.")
		@Max(value = 60, message = "Wait time cannot exceed 60 seconds")
		@ToolParam(description = "Number of seconds to wait.")
		public long timeToWaitSeconds;
	}

	@Override
	public ToolCallResponse run(final Params params, final ToolCallContext ctx)
	{
		try
		{
			//TODO For non POC solution it would be better to release the thread, and use a scheduler that would restore it once the time has passed
			Thread.sleep(Duration.ofSeconds(params.timeToWaitSeconds));
			return ToolCallResponse.proceed(ToolResponse.ok("Wait time of %s seconds is over".formatted(params.timeToWaitSeconds)), ctx);
		}
		catch (final InterruptedException e)
		{
			Thread.currentThread().interrupt();
			log.warn("Wait time in wait-tool was interrupted!", e);
			return ToolCallResponse.proceed(ToolResponse.err("Waiting was interrupted earlier"), ctx);
		}
	}
}

