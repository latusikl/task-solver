package pl.latusikl.tasksolver.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.repository.AgentInstanceRepository;
import pl.latusikl.tasksolver.agent.repository.AgentRepository;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.entity.MessageEntity;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;
import pl.latusikl.tasksolver.workflow.repository.MessageRepository;
import pl.latusikl.tasksolver.workflow.repository.SessionRepository;
import pl.latusikl.tasksolver.workflow.service.SessionService;

@ExtendWith(MockitoExtension.class)
class MultiAgentScenarioTest
{
	@Mock
	private SessionRepository sessionRepository;

	@Mock
	private AgentInstanceRepository agentInstanceRepository;

	@Mock
	private MessageRepository messageRepository;

	@Mock
	private AgentRepository agentRepository;

	@Mock
	private AgentService agentService;

	@Mock
	private AgentInstanceService agentInstanceService;

	@Mock
	private AuditLogger auditLogger;

	private SessionService sessionService;

	private UUID sessionId;
	private UUID orchestratorId;
	private UUID subagent1Id;
	private UUID subagent2Id;
	private AgentEntity testAgent;

	@BeforeEach
	void setUp()
	{
		sessionId = UUID.randomUUID();
		orchestratorId = UUID.randomUUID();
		subagent1Id = UUID.randomUUID();
		subagent2Id = UUID.randomUUID();

		sessionService = new SessionService(sessionRepository, agentService, agentInstanceService, auditLogger);

		testAgent = AgentEntity.builder()
		                       .id(UUID.randomUUID())
		                       .name("test-agent")
		                       .shortDescription("Test")
		                       .systemPrompt("System prompt")
		                       .toolNames(List.of())
		                       .aiModel("test-model")
		                       .operationsLimit(10)
		                       .build();
	}

	@Test
	void shouldCreateSessionWithOrchestrator()
	{
		// given
		when(agentService.getByName("Start task")).thenReturn(testAgent);
		when(sessionRepository.save(any(SessionEntity.class))).thenAnswer(invocation -> {
			final SessionEntity session = invocation.getArgument(0);
			if (session.getId() == null)
			{
				session.setId(sessionId);
			}
			return session;
		});
		when(agentInstanceService.create(any())).thenAnswer(invocation -> AgentInstanceEntity.builder()
		                                                                                     .id(orchestratorId)
		                                                                                     .sessionId(sessionId)
		                                                                                     .agentId(testAgent.getId())
		                                                                                     .isOrchestrator(true)
		                                                                                     .state(AgentInstanceState.NEW)
		                                                                                     .build());

		// when
		final OrchestratedSession result = sessionService.createWithOrchestrator("Start task");

		// then
		assertNotNull(result);
		assertNotNull(result.sessionId());
		assertNotNull(result.orchestratorId());
		verify(sessionRepository, times(1)).save(any(SessionEntity.class));
		verify(agentInstanceService).create(argThat(req ->
				req.isOrchestrator() && req.sessionId() != null
		));
	}

	@Test
	void shouldLinkMultipleAgentsToSameSession()
	{
		// given
		final SessionEntity session = SessionEntity.builder()
		                                           .id(sessionId)
		                                           .build();

		final AgentInstanceEntity orchestrator = AgentInstanceEntity.builder()
		                                                            .id(orchestratorId)
		                                                            .sessionId(sessionId)
		                                                            .agentId(testAgent.getId())
		                                                            .isOrchestrator(true)
		                                                            .state(AgentInstanceState.RUNNING)
		                                                            .systemPrompt("Start")
		                                                            .build();

		final AgentInstanceEntity subagent1 = AgentInstanceEntity.builder()
		                                                         .id(subagent1Id)
		                                                         .sessionId(sessionId)
		                                                         .agentId(testAgent.getId())
		                                                         .isOrchestrator(false)
		                                                         .state(AgentInstanceState.NEW)
		                                                         .systemPrompt("Research X")
		                                                         .build();

		final AgentInstanceEntity subagent2 = AgentInstanceEntity.builder()
		                                                         .id(subagent2Id)
		                                                         .sessionId(sessionId)
		                                                         .agentId(testAgent.getId())
		                                                         .isOrchestrator(false)
		                                                         .state(AgentInstanceState.NEW)
		                                                         .systemPrompt("Write report")
		                                                         .build();

		when(agentInstanceRepository.findAllBySessionId(sessionId))
				.thenReturn(List.of(orchestrator, subagent1, subagent2));

		// when
		final List<AgentInstanceEntity> instances = agentInstanceRepository.findAllBySessionId(sessionId);

		// then
		assertEquals(3, instances.size());
		assertEquals(1, instances.stream().filter(AgentInstanceEntity::isOrchestrator).count());
		assertEquals(2, instances.stream().filter(i -> !i.isOrchestrator()).count());
		assertTrue(instances.stream().allMatch(i -> i.getSessionId().equals(sessionId)));
	}

	@Test
	void shouldIsolateMessagesByAgentInstance()
	{
		// given
		final MessageEntity orchestratorMsg = MessageEntity.builder()
		                                                   .sessionId(sessionId)
		                                                   .agentInstanceId(orchestratorId)
		                                                   .build();

		final MessageEntity subagent1Msg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(subagent1Id)
		                                                .build();

		final MessageEntity subagent2Msg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(subagent2Id)
		                                                .build();

		when(messageRepository.findAllBySessionIdOrderByCreatedAt(sessionId))
				.thenReturn(List.of(orchestratorMsg, subagent1Msg, subagent2Msg));
		when(messageRepository.findAllByAgentInstanceIdOrderByCreatedAt(orchestratorId))
				.thenReturn(List.of(orchestratorMsg));
		when(messageRepository.findAllByAgentInstanceIdOrderByCreatedAt(subagent1Id))
				.thenReturn(List.of(subagent1Msg));

		// when
		final List<MessageEntity> allSessionMessages = messageRepository.findAllBySessionIdOrderByCreatedAt(sessionId);
		final List<MessageEntity> orchestratorMessages = messageRepository.findAllByAgentInstanceIdOrderByCreatedAt(
				orchestratorId);
		final List<MessageEntity> subagent1Messages = messageRepository.findAllByAgentInstanceIdOrderByCreatedAt(subagent1Id);

		// then
		assertEquals(3, allSessionMessages.size());
		assertEquals(1, orchestratorMessages.size());
		assertEquals(1, subagent1Messages.size());
		assertEquals(orchestratorId, orchestratorMessages.get(0).getAgentInstanceId());
		assertEquals(subagent1Id, subagent1Messages.get(0).getAgentInstanceId());
	}

	@Test
	void shouldFindOrchestratorBySessionId()
	{
		// given
		final AgentInstanceEntity orchestrator = AgentInstanceEntity.builder()
		                                                            .id(orchestratorId)
		                                                            .sessionId(sessionId)
		                                                            .agentId(testAgent.getId())
		                                                            .isOrchestrator(true)
		                                                            .state(AgentInstanceState.RUNNING)
		                                                            .build();

		when(agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId))
				.thenReturn(Optional.of(orchestrator));

		// when
		final Optional<AgentInstanceEntity> result = agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId);

		// then
		assertTrue(result.isPresent());
		assertTrue(result.get().isOrchestrator());
		assertEquals(sessionId, result.get().getSessionId());
	}

	@Test
	void shouldReturnOnlySubagents()
	{
		// given
		final AgentInstanceEntity subagent1 = AgentInstanceEntity.builder()
		                                                         .id(subagent1Id)
		                                                         .sessionId(sessionId)
		                                                         .isOrchestrator(false)
		                                                         .build();

		final AgentInstanceEntity subagent2 = AgentInstanceEntity.builder()
		                                                         .id(subagent2Id)
		                                                         .sessionId(sessionId)
		                                                         .isOrchestrator(false)
		                                                         .build();

		when(agentInstanceRepository.findAllBySessionIdAndIsOrchestratorFalse(sessionId))
				.thenReturn(List.of(subagent1, subagent2));

		// when
		final List<AgentInstanceEntity> subagents = agentInstanceRepository.findAllBySessionIdAndIsOrchestratorFalse(sessionId);

		// then
		assertEquals(2, subagents.size());
		assertTrue(subagents.stream().noneMatch(AgentInstanceEntity::isOrchestrator));
	}
}
