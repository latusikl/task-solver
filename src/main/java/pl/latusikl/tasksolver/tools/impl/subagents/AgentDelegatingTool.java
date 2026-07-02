package pl.latusikl.tasksolver.tools.impl.subagents;

import static pl.latusikl.tasksolver.tools.api.model.ToolResponse.ok;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Value;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreationDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceRunnerService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.service.MessageService;

@FunctionTool(name = "subagent-delegate", summary = "Delegate a task to a specialized sub-agent", description = """
		Allows creating a specialized sub-agent and delegate a specific task to it.
		Subagents don't have any memory or access to your context.
		Each start of the subagent is a new instance of the given agent type.
		Returns the response from the sub-agent after it finishes the task or error.
		""", paramsClass = AgentDelegatingTool.Params.class)
@Slf4j
@RequiredArgsConstructor
public class AgentDelegatingTool implements AnnotationDrivenTool<AgentDelegatingTool.Params>
{
	private final AgentInstanceService agentInstanceService;
	private final AgentInstanceRunnerService agentRunnerService;
	private final AgentService agentService;
	private final MessageService messageService;

	@Value("${ai.subagent.run-timeout}")
	private Duration subagentTimeout;

	public static class Params
	{
		@ToolParam(name = "agent_name", description = "Name of the agent to delegate the task to.")
		@JsonProperty("agent_name")
		@NotBlank
		public String agentName;

		@ToolParam(description = "Input instructions and data for the agent")
		@NotBlank
		public String input;
	}

	@Override
	public ToolCallResponse run(final Params params, final ToolCallContext ctx)
	{
		log.info("Delegating task to sub-agent '{}' in session: '{}'", params.agentName, ctx.sessionId());
		try
		{
			final AgentEntity agent = agentService.getByName(params.agentName);
			if (Boolean.FALSE.equals(agent.getSubagentAllowed()))
			{
				return ToolCallResponse.proceed(ToolResponse.err("No agent found with name '%s'".formatted(params.agentName)), ctx);
			}
			final AgentInstanceEntity instance = createInstance(agent, ctx);
			final InstanceExecutionCtx instanceInput = createInstanceInputCtx(params, ctx, instance, agent);

			//TODO For non POC we could consider paralles subagents running asynchronously
			final AgentInstanceOutput output = agentRunnerService.runAsync(instanceInput).get(subagentTimeout.toMillis(), TimeUnit.MILLISECONDS);

			if (output.executionState() == AgentLoopState.TOOL_STOP)
			{
				return ToolCallResponse.stop(ok(output.message(), output.data()), ctx);
			}
			return ToolCallResponse.proceed(ok(output.message(), output.data()), ctx);
		}
		catch (final AgentNotFoundException e)
		{
			log.warn("Delegation to subagent failed for session '{}'", ctx.sessionId(), e);
			return ToolCallResponse.proceed(ToolResponse.err("Agent with name '%s' doesn't exist.".formatted(params.agentName)), ctx);
		}
		catch (final InterruptedException e)
		{
			Thread.currentThread().interrupt();
			log.error("Task delegation to agent '{}' was interrupted.", params.agentName, e);
			return ToolCallResponse.proceed(ToolResponse.err("Task delegation to agent '%s' was interrupted. Unable to finish the task".formatted(params.agentName)), ctx);
		}
		catch (final TimeoutException _)
		{
			log.warn("Subagent execution timed out for session {}", ctx.sessionId());
			return ToolCallResponse.proceed(ToolResponse.err("Subagent execution timed out task was taking tooó long to finish."), ctx);
		}
		catch (final Exception e)
		{
			log.error("An error occurred while trying to delegate task to agent '{}' in session '{}'", params.agentName, ctx.sessionId(), e);
			return ToolCallResponse.proceed(ToolResponse.err("An unexpected error occurred while trying to delegate task to agent '%s'".formatted(params.agentName)), ctx);
		}
	}

	private InstanceExecutionCtx createInstanceInputCtx(final Params params, final ToolCallContext toolCtx, final AgentInstanceEntity instance, final AgentEntity agent)
	{
		final var usrMsg = messageService.toUserMessageContent(params.input);
		return new InstanceExecutionCtx(toolCtx.sessionId(), instance.getId(), agent.getId(), usrMsg, toolCtx.emitterCtx());
	}

	private AgentInstanceEntity createInstance(final AgentEntity agent, final ToolCallContext sessionData)
	{
		final AgentInstanceCreationDto creationDto = new AgentInstanceCreationDto(sessionData.sessionId(), agent.getId(), false);
		return agentInstanceService.create(creationDto);
	}
}
