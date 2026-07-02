package pl.latusikl.tasksolver.workflow.service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceRunnerService;
import pl.latusikl.tasksolver.common.util.Timer;
import pl.latusikl.tasksolver.sse.SseEventService;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;


@Slf4j
@Service
@RequiredArgsConstructor
public class AgenticWorkflowService
{
	private static final String DEFAULT_CTF_ORCHESTRATOR = "main-agent";

	private final AgentInstanceRunnerService agentRunnerService;
	private final MessageService messageService;
	private final SessionService sessionService;
	private final SseEventService sseEventService;


	public EmitterCtx startAgenticWorkflow(final String taskDescription)
	{
		final OrchestratedSession orchestratedSession = sessionService.createWithOrchestrator(DEFAULT_CTF_ORCHESTRATOR);
		return startAgent(orchestratedSession, wrapAsInitialPrompt(taskDescription));
	}

	private String wrapAsInitialPrompt(final String taskDescription)
	{
		return "CTF Task description: \n```text\n" + taskDescription + "\n```";
	}

	public EmitterCtx continueAgenticWorkflow(final UUID sessionId, final String userInput)
	{

		final OrchestratedSession orchestratedSession = sessionService.getSessionWithOrchestrator(sessionId);
		return startAgent(orchestratedSession, userInput);
	}

	private EmitterCtx startAgent(final OrchestratedSession orchestratedSession, final String userInput)
	{
		final EmitterCtx emitterCtx = sseEventService.createEmitterContext(orchestratedSession.session().getId());
		final Timer timer = Timer.start();

		final CompletableFuture<AgentInstanceOutput> futureOutput = agentRunnerService.runAsync(buildInstanceCtx(orchestratedSession, userInput, emitterCtx));
		emitterCtx.sendNoThrow(EventType.SESSION_STARTED, orchestratedSession.sessionId());

		futureOutput.whenComplete((output, error) -> {
			timer.stop();
			handleWorkflowComplete(orchestratedSession, timer, emitterCtx, output, error);
		});

		return emitterCtx;
	}

	private InstanceExecutionCtx buildInstanceCtx(final OrchestratedSession orchestratedSession, final String userInput, final EmitterCtx emitterContext)
	{
		final BaseMsg userMsg = messageService.toUserMessageContent(userInput);
		return new InstanceExecutionCtx(orchestratedSession.sessionId(),
				orchestratedSession.orchestratorId(),
				orchestratedSession.orchestrator().getAgentId(),
				userMsg,
				emitterContext);
	}

	private void handleWorkflowComplete(final OrchestratedSession orchestratedSession, final Timer timer, final EmitterCtx emitterContext, final AgentInstanceOutput output,
	                                    final Throwable error)
	{

		if (error != null)
		{
			handleWorkflowError(orchestratedSession, emitterContext, timer, error);
		}
		else
		{
			handleWorkflowRunComplete(orchestratedSession, emitterContext, timer, output);
		}
	}

	private void handleWorkflowError(final OrchestratedSession orchestratedSession, final EmitterCtx emitterContext, final Timer timer, final Throwable error)
	{
		log.warn("Agentic workflow execution failed for session: {}. Total time: {}, Error: {}", orchestratedSession.sessionId(), timer.formattedElapsedTime(), error.getMessage());
		emitterContext.sendNoThrow(EventType.ERROR, orchestratedSession.orchestratorId(), "Workflow execution stopped due to error: " + error.getMessage());
		sessionService.stop(orchestratedSession.sessionId(), "Workflow execution stopped due to error: " + error.getMessage());
		emitterContext.emitter().complete();
	}

	private void handleWorkflowRunComplete(final OrchestratedSession orchestratedSession, final EmitterCtx emitterContext, final Timer timer,
	                                       final AgentInstanceOutput output)
	{
		log.info("Agentic workflow run completed for session: {}. Total time: {}", orchestratedSession.sessionId(), timer.formattedElapsedTime());

		if (output.executionState() == AgentLoopState.AGENT_STOP)
		{
			sessionService.stop(orchestratedSession.sessionId());
			emitterContext.send(EventType.INFO, output.agentInstanceId(), "Agentic workflow is completed.\nTotal run time: " + timer.formattedElapsedTime());
			emitterContext.send(EventType.RESULT_MSG, output.agentInstanceId(), output.message());
			emitterContext.send(EventType.RESULT, output.agentInstanceId(), output.data());
		}
		else if (output.executionState() == AgentLoopState.TOOL_STOP)
		{
			sessionService.stop(orchestratedSession.sessionId());
			emitterContext.send(EventType.INFO, output.agentInstanceId(), "Agentic workflow is paused.\nTotal run time: " + timer.formattedElapsedTime());
			emitterContext.send(EventType.PAUSE_MSG, output.agentInstanceId(), output.message());
			emitterContext.send(EventType.RESULT, output.agentInstanceId(), output.data());
		}

		emitterContext.emitter().complete();
	}
}
