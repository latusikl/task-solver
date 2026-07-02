package pl.latusikl.tasksolver.workflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceRunnerService;
import pl.latusikl.tasksolver.sse.SseEventService;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.sse.model.SseEmitterContext;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkflowServiceTest
{
	@Mock
	private AgentInstanceRunnerService agentRunnerService;

	@Mock
	private MessageService messageService;

	@Mock
	private SessionService sessionService;

	@Mock
	private SseEventService sseEventService;

	@Mock
	private SseEmitter sseEmitter;

	@InjectMocks
	private AgenticWorkflowService workflowService;

	private UUID sessionId;
	private UUID orchestratorInstanceId;
	private EmitterCtx emitterContext;
	private OrchestratedSession sessionWithOrchestrator;
	private StandardMsg userMessage;

	private static String eventBlob(final Set<ResponseBodyEmitter.DataWithMediaType> event)
	{
		final StringBuilder sb = new StringBuilder();
		for (final ResponseBodyEmitter.DataWithMediaType part : event)
		{
			sb.append(part.getData());
		}
		return sb.toString();
	}

	@BeforeEach
	void setUp()
	{
		sessionId = UUID.randomUUID();
		orchestratorInstanceId = UUID.randomUUID();
		emitterContext = new SseEmitterContext(sessionId, new AtomicInteger(0), sseEmitter);
		final SessionEntity sessionEntity = SessionEntity.builder().id(sessionId).build();
		final AgentInstanceEntity orchestratorEntity = AgentInstanceEntity.builder()
		                                                                  .id(orchestratorInstanceId)
		                                                                  .agentId(UUID.randomUUID())
		                                                                  .build();
		sessionWithOrchestrator = OrchestratedSession.builder()
		                                             .session(sessionEntity)
		                                             .orchestrator(orchestratorEntity)
		                                             .build();
		userMessage = StandardMsg.builder().role(BaseMsg.Role.USER).content("user-msg").build();

		when(sessionService.createWithOrchestrator("ctf-agent")).thenReturn(sessionWithOrchestrator);
		when(sseEventService.createEmitterContext(sessionId)).thenReturn(emitterContext);
	}

	@Test
	void shouldEmitSessionStartedBeforeAnyOtherEventOnWorkflowStart() throws IOException
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "all good",
				"result-payload", AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor =
				ArgumentCaptor.forClass(Set.class);
		verify(sseEmitter, times(4)).send(captor.capture());

		final String firstEvent = eventBlob(captor.getAllValues().get(0));
		assertThat(firstEvent).contains("event:" + EventType.SESSION_STARTED.name());
		assertThat(firstEvent).contains(sessionId.toString());
	}

	@Test
	void shouldEmitInfoThenResultMsgThenResultOnAgentStop() throws IOException
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "all good",
				"result-payload", AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		final InOrder inOrder = Mockito.inOrder(sseEmitter);
		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor =
				ArgumentCaptor.forClass(Set.class);
		inOrder.verify(sseEmitter, times(4)).send(captor.capture());

		final var sentEvents = captor.getAllValues();
		assertThat(sentEvents).hasSize(4);
		assertThat(eventBlob(sentEvents.get(0))).contains("event:" + EventType.SESSION_STARTED.name());
		assertThat(eventBlob(sentEvents.get(1))).contains("event:" + EventType.INFO.name());
		assertThat(eventBlob(sentEvents.get(2))).contains("event:" + EventType.RESULT_MSG.name());
		assertThat(eventBlob(sentEvents.get(3))).contains("event:" + EventType.RESULT.name());

		verify(sseEmitter).complete();
	}

	@Test
	void shouldCallStopOnAgentStop()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "ok", null,
				AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService).stop(eq(sessionId));
	}

	@Test
	void shouldNotCallStopWithReasonWhenWorkflowCompletesSuccessfully()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "ok", null,
				AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService, never()).stop(any(UUID.class), any());
	}

	@Test
	void shouldEmitSingleErrorEventOnWorkflowFailure() throws IOException
	{
		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.failedFuture(new RuntimeException("boom")));

		workflowService.startAgenticWorkflow("hello");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor =
				ArgumentCaptor.forClass(Set.class);
		verify(sseEmitter, times(2)).send(captor.capture());
		assertThat(eventBlob(captor.getAllValues().get(1))).contains("event:" + EventType.ERROR.name());

		verify(sseEmitter).complete();
	}

	@Test
	void shouldCallChangeStateStopWithErrorMessageWhenWorkflowFails()
	{
		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.failedFuture(new RuntimeException("boom")));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService, times(1)).stop(eq(sessionId), contains("Workflow execution stopped due to error"));
	}

	@Test
	void shouldNotMaskWorkflowFailureWhenSseSendThrows() throws IOException
	{
		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.failedFuture(new RuntimeException("boom")));
		Mockito.doThrow(new IOException("client gone")).when(sseEmitter).send(any(Set.class));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService).stop(eq(sessionId), contains("Workflow execution stopped due to error"));
	}

	@Test
	void shouldPassEmitterContextAndSessionDataIntoInstanceExecutionCtx()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "ok", null,
				AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		final ArgumentCaptor<InstanceExecutionCtx> captor = ArgumentCaptor.forClass(InstanceExecutionCtx.class);
		verify(agentRunnerService).runAsync(captor.capture());

		final InstanceExecutionCtx captured = captor.getValue();
		assertThat(captured).isNotNull();
		assertThat(captured.sessionId()).isEqualTo(sessionId);
		assertThat(captured.instanceId()).isEqualTo(orchestratorInstanceId);
		assertThat(captured.emitterCtx()).isSameAs(emitterContext);
		assertThat(captured.usrInputMsg()).isSameAs(userMessage);
	}

	@Test
	void shouldWrapTaskDescriptionWithCtfTaskPrefix()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "ok", null,
				AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		final ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
		verify(messageService).toUserMessageContent(promptCaptor.capture());

		final String prompt = promptCaptor.getValue();
		assertThat(prompt).contains("CTF Task description:");
		assertThat(prompt).contains("hello");
	}

	@Test
	void shouldCreateSessionWithDefaultOrchestratorWhenStartingWorkflow()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "ok", null,
				AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService).createWithOrchestrator("ctf-agent");
	}

	@Test
	void shouldCallStopWhenToolStopOccurs()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId,
				"awaiting input", null, AgentLoopState.TOOL_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService, times(1)).stop(eq(sessionId));
	}

	@Test
	void shouldEmitPausedInfoEventOnToolStop() throws IOException
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId,
				"awaiting input", null, AgentLoopState.TOOL_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor =
				ArgumentCaptor.forClass(Set.class);
		verify(sseEmitter, times(3)).send(captor.capture());

		final String secondEvent = eventBlob(captor.getAllValues().get(1));
		assertThat(secondEvent).contains("event:" + EventType.INFO.name());
		assertThat(secondEvent.toLowerCase()).contains("paused");
	}

	@Test
	void shouldNotCallStopWithReasonWhenAgentStopOccurs()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "done", null,
				AgentLoopState.AGENT_STOP);

		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.startAgenticWorkflow("hello");

		verify(sessionService, never()).stop(any(UUID.class), any());
	}

	@Test
	void shouldGetExistingSessionAndStartAgentWhenContinuingWorkflow()
	{
		final AgentInstanceOutput output = new AgentInstanceOutput(sessionId, orchestratorInstanceId, "ok", null,
				AgentLoopState.AGENT_STOP);

		when(sessionService.getSessionWithOrchestrator(sessionId)).thenReturn(sessionWithOrchestrator);
		when(messageService.toUserMessageContent(any())).thenReturn(userMessage);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		workflowService.continueAgenticWorkflow(sessionId, "continue");

		verify(sessionService).getSessionWithOrchestrator(sessionId);
		verify(sessionService, never()).createWithOrchestrator(any());
		verify(agentRunnerService).runAsync(any(InstanceExecutionCtx.class));
	}
}
