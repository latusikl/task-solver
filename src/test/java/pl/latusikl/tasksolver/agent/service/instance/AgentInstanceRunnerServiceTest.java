package pl.latusikl.tasksolver.agent.service.instance;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceInvalidStateException;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;

@ExtendWith(MockitoExtension.class)
class AgentInstanceRunnerServiceTest
{
	@Mock
	private AgentInstanceExecutor instanceExecutor;

	@Mock
	private AgentInstanceService instanceService;

	@InjectMocks
	private AgentInstanceRunnerService runnerService;

	private UUID instanceId;
	private UUID sessionId;
	private UUID agentId;
	private AgentInstanceEntity testInstance;
	private InstanceExecutionCtx ctx;

	@BeforeEach
	void setUp()
	{
		instanceId = UUID.randomUUID();
		sessionId = UUID.randomUUID();
		agentId = UUID.randomUUID();

		testInstance = AgentInstanceEntity.builder()
		                                  .id(instanceId)
		                                  .sessionId(sessionId)
		                                  .agentId(agentId)
		                                  .state(AgentInstanceState.NEW)
		                                  .systemPrompt("prompt")
		                                  .build();

		final StandardMsg userMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.USER)
		                                       .content("run this")
		                                       .build();
		final EmitterCtx emitterCtx = mock(EmitterCtx.class);
		ctx = new InstanceExecutionCtx(sessionId, instanceId, agentId, userMsg, emitterCtx);
	}

	@Test
	void shouldTransitionToRunningAndDelegateAsyncWhenInstanceIsNew()
	{
		// given
		testInstance.setState(AgentInstanceState.NEW);
		when(instanceService.getById(instanceId)).thenReturn(testInstance);
		when(instanceService.changeState(any(AgentInstanceEntity.class), eq(AgentInstanceState.RUNNING)))
				.thenReturn(testInstance);

		// when
		runnerService.runAsync(ctx);

		// then
		verify(instanceService).changeState(testInstance, AgentInstanceState.RUNNING);
		verify(instanceExecutor).execAsync(ctx);
	}

	@Test
	void shouldTransitionToRunningAndDelegateAsyncWhenInstanceIsStopped()
	{
		// given
		testInstance.setState(AgentInstanceState.STOP);
		when(instanceService.getById(instanceId)).thenReturn(testInstance);
		when(instanceService.changeState(any(AgentInstanceEntity.class), eq(AgentInstanceState.RUNNING)))
				.thenReturn(testInstance);

		// when
		runnerService.runAsync(ctx);

		// then
		verify(instanceService).changeState(testInstance, AgentInstanceState.RUNNING);
		verify(instanceExecutor).execAsync(ctx);
	}

	@Test
	void shouldThrowInvalidStateExceptionWhenRunningAsyncWithFailedInstance()
	{
		// given
		testInstance.setState(AgentInstanceState.FAILED);
		when(instanceService.getById(instanceId)).thenReturn(testInstance);

		// when / then
		assertThatThrownBy(() -> runnerService.runAsync(ctx))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(instanceExecutor, never()).execAsync(any());
	}

	@Test
	void shouldThrowInvalidStateExceptionWhenRunningAsyncWithRunningInstance()
	{
		// given
		testInstance.setState(AgentInstanceState.RUNNING);
		when(instanceService.getById(instanceId)).thenReturn(testInstance);

		// when / then
		assertThatThrownBy(() -> runnerService.runAsync(ctx))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(instanceExecutor, never()).execAsync(any());
	}

	@Test
	void shouldTransitionToRunningAndDelegateSyncWhenInstanceIsNew()
	{
		// given
		testInstance.setState(AgentInstanceState.NEW);
		when(instanceService.getById(instanceId)).thenReturn(testInstance);
		when(instanceService.changeState(any(AgentInstanceEntity.class), eq(AgentInstanceState.RUNNING)))
				.thenReturn(testInstance);

		// when
		runnerService.runSync(ctx);

		// then
		verify(instanceService).changeState(testInstance, AgentInstanceState.RUNNING);
		verify(instanceExecutor).execSync(ctx);
	}

	@Test
	void shouldThrowInvalidStateExceptionWhenRunningSyncWithInvalidState()
	{
		// given
		testInstance.setState(AgentInstanceState.FAILED);
		when(instanceService.getById(instanceId)).thenReturn(testInstance);

		// when / then
		assertThatThrownBy(() -> runnerService.runSync(ctx))
				.isInstanceOf(AgentInstanceInvalidStateException.class);
		verify(instanceExecutor, never()).execSync(any());
	}
}
