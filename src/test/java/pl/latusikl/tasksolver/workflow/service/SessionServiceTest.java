package pl.latusikl.tasksolver.workflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceNotFoundException;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;
import pl.latusikl.tasksolver.workflow.entity.SessionState;
import pl.latusikl.tasksolver.workflow.exception.SessionNotFoundException;
import pl.latusikl.tasksolver.workflow.repository.SessionRepository;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest
{
	@Mock
	private SessionRepository sessionRepository;

	@Mock
	private AgentService agentService;

	@Mock
	private AgentInstanceService agentInstanceService;

	@InjectMocks
	private SessionService sessionService;

	@Test
	void getSessionWithOrchestratorData_returnsCorrectFields()
	{
		final UUID sessionId = UUID.randomUUID();
		final UUID instanceId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();
		final String agentName = "my-agent";

		final SessionEntity session = SessionEntity.builder().id(sessionId).build();
		final AgentInstanceEntity orchestrator = AgentInstanceEntity.builder()
		                                                            .id(instanceId)
		                                                            .sessionId(sessionId)
		                                                            .agentId(agentId)
		                                                            .agentName(agentName)
		                                                            .isOrchestrator(true)
		                                                            .state(AgentInstanceState.NEW)
		                                                            .systemPrompt("prompt")
		                                                            .build();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
		when(agentInstanceService.getOrchestratorForSession(sessionId)).thenReturn(orchestrator);

		final OrchestratedSession result = sessionService.getSessionWithOrchestrator(sessionId);

		assertNotNull(result);
		assertThat(result.sessionId()).isEqualTo(sessionId);
		assertThat(result.orchestratorId()).isEqualTo(instanceId);
		assertThat(result.orchestrator().getAgentName()).isEqualTo(agentName);
	}

	@Test
	void getSessionData_sessionWithOrchestratorNotFound_throwsException()
	{
		final UUID sessionId = UUID.randomUUID();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.empty());

		assertThrows(SessionNotFoundException.class, () -> sessionService.getSessionWithOrchestrator(sessionId));
	}

	@Test
	void getSessionWithOrchestratorData_orchestratorNotFound_throwsException()
	{
		final UUID sessionId = UUID.randomUUID();
		final SessionEntity session = SessionEntity.builder().id(sessionId).build();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
		when(agentInstanceService.getOrchestratorForSession(sessionId))
				.thenThrow(new AgentInstanceNotFoundException(sessionId));

		assertThrows(AgentInstanceNotFoundException.class, () -> sessionService.getSessionWithOrchestrator(sessionId));
	}

	@Test
	void createWithOrchestrator_returnsSessionWithMainAgent()
	{
		final String agentName = "orchestrator-agent";
		final UUID agentId = UUID.randomUUID();
		final UUID sessionId = UUID.randomUUID();
		final UUID instanceId = UUID.randomUUID();

		final AgentEntity agent = AgentEntity.builder()
		                                     .id(agentId)
		                                     .name(agentName)
		                                     .systemPrompt("sys-prompt")
		                                     .build();
		final SessionEntity savedSession = SessionEntity.builder().id(sessionId).build();
		final AgentInstanceEntity savedInstance = AgentInstanceEntity.builder()
		                                                             .id(instanceId)
		                                                             .sessionId(sessionId)
		                                                             .agentId(agentId)
		                                                             .agentName(agentName)
		                                                             .isOrchestrator(true)
		                                                             .state(AgentInstanceState.NEW)
		                                                             .systemPrompt("sys-prompt")
		                                                             .build();

		when(agentService.getByName(agentName)).thenReturn(agent);
		when(sessionRepository.save(any())).thenReturn(savedSession);
		when(agentInstanceService.create(any())).thenReturn(savedInstance);

		final var result = sessionService.createWithOrchestrator(agentName);

		assertNotNull(result);
		assertThat(result.sessionId()).isEqualTo(sessionId);
		assertThat(result.orchestratorId()).isEqualTo(instanceId);
		assertThat(result.orchestrator().getAgentName()).isEqualTo(agentName);
	}

	// --- stop() tests ---

	@Test
	void shouldTerminateAllSubagentsAndStopOrchestratorWhenStopped()
	{
		final UUID sessionId = UUID.randomUUID();
		final SessionEntity session = SessionEntity.builder().id(sessionId).state(SessionState.RUNNING).build();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

		sessionService.stop(sessionId, "stopped");

		verify(agentInstanceService).terminateAllSubagentsForSession(eq(sessionId), anyString());
		verify(agentInstanceService).stopOrchestratorAgent(eq(sessionId), anyString());
		verify(sessionRepository).save(any(SessionEntity.class));
	}

	@Test
	void shouldSetSessionStateToStopWhenStopped()
	{
		final UUID sessionId = UUID.randomUUID();
		final SessionEntity session = SessionEntity.builder().id(sessionId).state(SessionState.RUNNING).build();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

		sessionService.stop(sessionId);

		final ArgumentCaptor<SessionEntity> captor = ArgumentCaptor.forClass(SessionEntity.class);
		verify(sessionRepository).save(captor.capture());
		assertThat(captor.getValue().getState()).isEqualTo(SessionState.STOP);
	}

	@Test
	void shouldBeNoOpWhenStopCalledForUnknownSession()
	{
		final UUID sessionId = UUID.randomUUID();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.empty());

		sessionService.stop(sessionId, "irrelevant");

		verifyNoInteractions(agentInstanceService);
		verify(sessionRepository, never()).save(any());
	}

	@Test
	void shouldPassProvidedReasonToTerminateSubagentsOnStop()
	{
		final UUID sessionId = UUID.randomUUID();
		final SessionEntity session = SessionEntity.builder().id(sessionId).state(SessionState.RUNNING).build();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

		sessionService.stop(sessionId, "custom reason");

		verify(agentInstanceService).terminateAllSubagentsForSession(eq(sessionId), eq("custom reason"));
	}

	@Test
	void shouldUseDefaultReasonWhenNullReasonProvidedOnStop()
	{
		final UUID sessionId = UUID.randomUUID();
		final SessionEntity session = SessionEntity.builder().id(sessionId).state(SessionState.RUNNING).build();

		when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

		sessionService.stop(sessionId, null);

		verify(agentInstanceService).terminateAllSubagentsForSession(eq(sessionId), contains("Session stopped"));
	}
}
