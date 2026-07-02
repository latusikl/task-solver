package pl.latusikl.tasksolver.agent.service.instance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.convert.ConversionService;

import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreationDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceInvalidStateException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceNotFoundException;
import pl.latusikl.tasksolver.agent.repository.AgentInstanceRepository;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.logging.AuditLogger;

@ExtendWith(MockitoExtension.class)
class AgentInstanceServiceTest
{
	@Mock
	private AgentInstanceRepository agentInstanceRepository;

	@Mock
	private AgentService agentService;

	@Mock
	private ConversionService conversionService;

	@Mock
	private AuditLogger auditLogger;

	@InjectMocks
	private AgentInstanceService agentInstanceService;

	private AgentEntity testAgent;
	private AgentInstanceEntity testInstance;
	private AgentInstanceCreationDto createRequest;
	private UUID instanceId;
	private UUID agentId;
	private UUID sessionId;

	@BeforeEach
	void setUp()
	{
		agentId = UUID.randomUUID();
		instanceId = UUID.randomUUID();
		sessionId = UUID.randomUUID();

		testAgent = AgentEntity.builder()
		                       .id(agentId)
		                       .name("test-agent")
		                       .shortDescription("Test description")
		                       .systemPrompt("You are a test agent")
		                       .toolNames(List.of())
		                       .aiModel("test-model")
		                       .operationsLimit(10)
		                       .build();

		testInstance = AgentInstanceEntity.builder()
		                                  .id(instanceId)
		                                  .sessionId(sessionId)
		                                  .agentId(agentId)
		                                  .isOrchestrator(false)
		                                  .state(AgentInstanceState.NEW)
		                                  .systemPrompt("Hello agent")
		                                  .build();

		createRequest = AgentInstanceCreationDto.builder()
		                                        .sessionId(sessionId)
		                                        .agentId(agentId)
		                                        .isOrchestrator(false)
		                                        .build();
	}

	@Test
	void shouldCreateNewInstance_whenAgentIsValid()
	{
		// given
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(conversionService.convert(any(), eq(AgentInstanceEntity.class))).thenReturn(testInstance);
		when(agentInstanceRepository.saveAndFlush(any(AgentInstanceEntity.class))).thenReturn(testInstance);

		// when
		final AgentInstanceEntity result = agentInstanceService.create(createRequest);

		// then
		assertThat(result).isNotNull();
		assertThat(result.getState()).isEqualTo(AgentInstanceState.NEW);
		assertThat(result.getSessionId()).isEqualTo(sessionId);
		verify(agentInstanceRepository).saveAndFlush(any(AgentInstanceEntity.class));
	}

	@Test
	void shouldThrowException_whenCreatingSecondOrchestrator()
	{
		// given
		final AgentInstanceCreationDto orchestratorRequest = AgentInstanceCreationDto.builder()
		                                                                             .sessionId(sessionId)
		                                                                             .agentId(agentId)
		                                                                             .isOrchestrator(true)
		                                                                             .build();
		when(agentInstanceRepository.existsBySessionIdAndIsOrchestratorTrue(sessionId)).thenReturn(true);

		// when / then
		assertThatThrownBy(() -> agentInstanceService.create(orchestratorRequest))
				.isInstanceOf(AgentDefinitionInvalidException.class);
		verify(agentInstanceRepository, never()).saveAndFlush(any());
	}

	@Test
	void shouldReturnInstance_whenInstanceExists()
	{
		// given
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when
		final AgentInstanceEntity result = agentInstanceService.getById(instanceId);

		// then
		assertThat(result).isNotNull();
		assertThat(result.getId()).isEqualTo(instanceId);
	}

	@Test
	void shouldThrowAgentInstanceNotFoundException_whenInstanceDoesNotExist()
	{
		// given
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> agentInstanceService.getById(instanceId))
				.isInstanceOf(AgentInstanceNotFoundException.class);
	}

	@Test
	void shouldMarkAsFailed_whenTerminatingRunningInstance()
	{
		// given
		testInstance.setState(AgentInstanceState.RUNNING);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));
		when(agentInstanceRepository.save(any(AgentInstanceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// when
		final AgentInstanceEntity result = agentInstanceService.terminate(instanceId, "manual stop");

		// then
		assertThat(result.getState()).isEqualTo(AgentInstanceState.FAILED);
		assertThat(result.getFinishReason()).isEqualTo("manual stop");
	}

	@Test
	void shouldSkipTerminationAndReturnUnchanged_whenInstanceIsNew()
	{
		// given
		testInstance.setState(AgentInstanceState.NEW);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when
		final AgentInstanceEntity result = agentInstanceService.terminate(instanceId, "abort new");

		// then
		assertThat(result.getState()).isEqualTo(AgentInstanceState.NEW);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldSkipTerminationAndReturnUnchanged_whenInstanceAlreadyStopped()
	{
		// given
		testInstance.setState(AgentInstanceState.STOP);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when
		final AgentInstanceEntity result = agentInstanceService.terminate(instanceId, "ignored");

		// then
		assertThat(result.getState()).isEqualTo(AgentInstanceState.STOP);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldSkipTerminationAndReturnUnchanged_whenInstanceAlreadyFailed()
	{
		// given
		testInstance.setState(AgentInstanceState.FAILED);
		testInstance.setFinishReason("previous error");
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when
		final AgentInstanceEntity result = agentInstanceService.terminate(instanceId, "new msg");

		// then
		assertThat(result.getState()).isEqualTo(AgentInstanceState.FAILED);
		assertThat(result.getFinishReason()).isEqualTo("previous error");
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldThrowNotFoundException_whenTerminatingUnknownInstance()
	{
		// given
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> agentInstanceService.terminate(instanceId, "irrelevant"))
				.isInstanceOf(AgentInstanceNotFoundException.class);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldIncrementCounter_whenCalledOnExistingInstance()
	{
		// given
		testInstance.setToolCallsCounter(5);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));
		when(agentInstanceRepository.save(any(AgentInstanceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// when
		agentInstanceService.incrementToolCallCounter(instanceId);

		// then
		verify(agentInstanceRepository).save(argThat(entity -> entity.getToolCallsCounter() == 6));
	}

	@Test
	void shouldStopInstance_whenRunning()
	{
		// given
		testInstance.setState(AgentInstanceState.RUNNING);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));
		when(agentInstanceRepository.save(any(AgentInstanceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// when
		final AgentInstanceEntity result = agentInstanceService.stopInstance(instanceId, "pausing workflow");

		// then
		assertThat(result.getState()).isEqualTo(AgentInstanceState.STOP);
		assertThat(result.getFinishReason()).isEqualTo("pausing workflow");
		verify(agentInstanceRepository).save(argThat(e -> e.getState() == AgentInstanceState.STOP && "pausing workflow".equals(e.getFinishReason())));
	}

	@Test
	void shouldThrowInvalidState_whenStoppingNewInstance()
	{
		// given
		testInstance.setState(AgentInstanceState.NEW);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when / then
		assertThatThrownBy(() -> agentInstanceService.stopInstance(instanceId, "reason"))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldThrowInvalidState_whenStoppingAlreadyStoppedInstance()
	{
		// given
		testInstance.setState(AgentInstanceState.STOP);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when / then
		assertThatThrownBy(() -> agentInstanceService.stopInstance(instanceId, "reason"))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldThrowInvalidState_whenStoppingFailedInstance()
	{
		// given
		testInstance.setState(AgentInstanceState.FAILED);
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.of(testInstance));

		// when / then
		assertThatThrownBy(() -> agentInstanceService.stopInstance(instanceId, "reason"))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldThrowNotFoundException_whenStoppingUnknownInstance()
	{
		// given
		when(agentInstanceRepository.findById(instanceId)).thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> agentInstanceService.stopInstance(instanceId, "reason"))
				.isInstanceOf(AgentInstanceNotFoundException.class);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldTerminateRunningInstances_whenTerminateAllForSession()
	{
		// given
		final AgentInstanceEntity running1 = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .sessionId(sessionId)
		                                                        .state(AgentInstanceState.RUNNING)
		                                                        .systemPrompt("p")
		                                                        .build();
		final AgentInstanceEntity running2 = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .sessionId(sessionId)
		                                                        .state(AgentInstanceState.RUNNING)
		                                                        .systemPrompt("p")
		                                                        .build();
		when(agentInstanceRepository.findAllBySessionIdAndState(sessionId, AgentInstanceState.RUNNING))
				.thenReturn(List.of(running1, running2));
		when(agentInstanceRepository.save(any(AgentInstanceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// when
		agentInstanceService.terminateAllAgentsForSession(sessionId, "session ended");

		// then
		verify(agentInstanceRepository).findAllBySessionIdAndState(sessionId, AgentInstanceState.RUNNING);
		assertThat(running1.getState()).isEqualTo(AgentInstanceState.FAILED);
		assertThat(running2.getState()).isEqualTo(AgentInstanceState.FAILED);
	}

	@Test
	void shouldTerminateRunningSubagents_whenTerminateAllSubagentsForSession()
	{
		// given
		final AgentInstanceEntity subagent = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .sessionId(sessionId)
		                                                        .isOrchestrator(false)
		                                                        .state(AgentInstanceState.RUNNING)
		                                                        .systemPrompt("p")
		                                                        .build();
		when(agentInstanceRepository.findAllBySessionIdAndStateAndIsOrchestrator(sessionId, AgentInstanceState.RUNNING, false))
				.thenReturn(List.of(subagent));
		when(agentInstanceRepository.save(any(AgentInstanceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// when
		agentInstanceService.terminateAllSubagentsForSession(sessionId, "cleanup");

		// then
		verify(agentInstanceRepository).findAllBySessionIdAndStateAndIsOrchestrator(sessionId, AgentInstanceState.RUNNING, false);
		assertThat(subagent.getState()).isEqualTo(AgentInstanceState.FAILED);
	}

	@Test
	void shouldStopOrchestrator_whenOrchestratorIsRunning()
	{
		// given
		final AgentInstanceEntity orchestrator = AgentInstanceEntity.builder()
		                                                            .id(UUID.randomUUID())
		                                                            .sessionId(sessionId)
		                                                            .isOrchestrator(true)
		                                                            .state(AgentInstanceState.RUNNING)
		                                                            .systemPrompt("p")
		                                                            .build();
		when(agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId))
				.thenReturn(Optional.of(orchestrator));
		when(agentInstanceRepository.save(any(AgentInstanceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		// when
		agentInstanceService.stopOrchestratorAgent(sessionId, "session stopped");

		// then
		assertThat(orchestrator.getState()).isEqualTo(AgentInstanceState.STOP);
		assertThat(orchestrator.getFinishReason()).isEqualTo("session stopped");
		verify(agentInstanceRepository).save(argThat(e -> e.getState() == AgentInstanceState.STOP && "session stopped".equals(e.getFinishReason())));
	}

	@Test
	void shouldThrowInvalidState_whenStoppingOrchestratorNotInRunningState()
	{
		// given
		final AgentInstanceEntity orchestrator = AgentInstanceEntity.builder()
		                                                            .id(UUID.randomUUID())
		                                                            .sessionId(sessionId)
		                                                            .isOrchestrator(true)
		                                                            .state(AgentInstanceState.STOP)
		                                                            .systemPrompt("p")
		                                                            .build();
		when(agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId))
				.thenReturn(Optional.of(orchestrator));

		// when / then
		assertThatThrownBy(() -> agentInstanceService.stopOrchestratorAgent(sessionId, "session stopped"))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(agentInstanceRepository, never()).save(any());
	}

	@Test
	void shouldThrowNotFound_whenStoppingOrchestratorWithNoOrchestrator()
	{
		// given
		when(agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId))
				.thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> agentInstanceService.stopOrchestratorAgent(sessionId, "session stopped"))
				.isInstanceOf(AgentInstanceNotFoundException.class);
	}

	@Test
	void shouldReturnOrchestrator_whenOrchestratorExistsForSession()
	{
		// given
		final AgentInstanceEntity orchestrator = AgentInstanceEntity.builder()
		                                                            .id(UUID.randomUUID())
		                                                            .sessionId(sessionId)
		                                                            .isOrchestrator(true)
		                                                            .state(AgentInstanceState.RUNNING)
		                                                            .systemPrompt("p")
		                                                            .build();
		when(agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId))
				.thenReturn(Optional.of(orchestrator));

		// when
		final AgentInstanceEntity result = agentInstanceService.getOrchestratorForSession(sessionId);

		// then
		assertThat(result).isNotNull();
		assertThat(result.isOrchestrator()).isTrue();
		assertThat(result.getSessionId()).isEqualTo(sessionId);
	}

	@Test
	void shouldThrowNotFound_whenNoOrchestratorForSession()
	{
		// given
		when(agentInstanceRepository.findBySessionIdAndIsOrchestratorTrue(sessionId))
				.thenReturn(Optional.empty());

		// when / then
		assertThatThrownBy(() -> agentInstanceService.getOrchestratorForSession(sessionId))
				.isInstanceOf(AgentInstanceNotFoundException.class);
	}
}
