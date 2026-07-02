package pl.latusikl.tasksolver.tools.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceRunnerService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.subagents.AgentDelegatingTool;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import pl.latusikl.tasksolver.workflow.service.MessageService;

@ExtendWith(MockitoExtension.class)
class AgentDelegatingToolTest
{
	@Mock
	private AgentInstanceService agentInstanceService;

	@Mock
	private AgentInstanceRunnerService agentRunnerService;

	@Mock
	private AgentService agentService;

	@Mock
	private MessageService messageService;

	private AgentDelegatingTool tool;

	private ToolCallContext sessionData;
	private AgentDelegatingTool.Params params;

	@BeforeEach
	void setUp()
	{
		tool = new AgentDelegatingTool(agentInstanceService, agentRunnerService, agentService, messageService);
		ReflectionTestUtils.setField(tool, "subagentTimeout", Duration.ofSeconds(5));
		sessionData = new ToolCallContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(UUID.randomUUID()), "call-" + UUID.randomUUID());
		params = new AgentDelegatingTool.Params();
		params.agentName = "test-agent";
		params.input = "Do something useful";
	}

	@Test
	void shouldDelegateSuccessfully_whenAgentExistsAndIsAllowed()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("test-agent")
		                                     .subagentAllowed(true)
		                                     .build();
		final AgentInstanceEntity instance = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .build();
		final StandardMsg userMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.USER)
		                                       .content("Do something useful")
		                                       .build();
		final AgentInstanceOutput output = new AgentInstanceOutput(
				sessionData.sessionId(), instance.getId(), "Task done", null, AgentLoopState.AGENT_STOP);

		when(agentService.getByName("test-agent")).thenReturn(agent);
		when(agentInstanceService.create(any())).thenReturn(instance);
		when(messageService.toUserMessageContent("Do something useful")).thenReturn(userMsg);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		// when
		final ToolCallResponse result = tool.run(params, sessionData);

		// then
		assertTrue(result.response().success());
		assertEquals("Task done", result.response().message());
		assertFalse(result.isToolStop());
	}

	@Test
	void shouldReturnError_whenAgentNotFound()
	{
		// given
		when(agentService.getByName("test-agent")).thenThrow(new AgentNotFoundException("test-agent"));

		// when
		final ToolCallResponse result = tool.run(params, sessionData);

		// then
		assertFalse(result.response().success());
		assertNotNull(result.response().error());
		assertTrue(result.response().error().contains("doesn't exist"));
	}

	@Test
	void shouldReturnError_whenSubagentNotAllowed()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("test-agent")
		                                     .subagentAllowed(false)
		                                     .build();
		when(agentService.getByName("test-agent")).thenReturn(agent);

		// when
		final ToolCallResponse result = tool.run(params, sessionData);

		// then
		assertFalse(result.response().success());
		assertNotNull(result.response().error());
		assertTrue(result.response().error().contains("No agent found"));
	}

	@Test
	void shouldReturnError_whenAsyncExecutionFails()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("test-agent")
		                                     .subagentAllowed(true)
		                                     .build();
		final AgentInstanceEntity instance = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .build();
		final StandardMsg userMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.USER)
		                                       .content("Do something useful")
		                                       .build();

		when(agentService.getByName("test-agent")).thenReturn(agent);
		when(agentInstanceService.create(any())).thenReturn(instance);
		when(messageService.toUserMessageContent("Do something useful")).thenReturn(userMsg);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.failedFuture(new TimeoutException("Timed out")));

		// when
		final ToolCallResponse result = tool.run(params, sessionData);

		// then
		assertFalse(result.response().success());
		assertNotNull(result.response().error());
		assertTrue(result.response().error().contains("unexpected error"));
	}

	@Test
	void shouldPropagateToolStop_whenSubAgentReturnsToolStop()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("test-agent")
		                                     .subagentAllowed(true)
		                                     .build();
		final AgentInstanceEntity instance = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .build();
		final StandardMsg userMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.USER)
		                                       .content("Do something useful")
		                                       .build();
		final AgentInstanceOutput output = new AgentInstanceOutput(
				sessionData.sessionId(), instance.getId(), "Need clarification", null, AgentLoopState.TOOL_STOP);

		when(agentService.getByName("test-agent")).thenReturn(agent);
		when(agentInstanceService.create(any())).thenReturn(instance);
		when(messageService.toUserMessageContent("Do something useful")).thenReturn(userMsg);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		// when
		final ToolCallResponse result = tool.run(params, sessionData);

		// then
		assertTrue(result.isToolStop());
		assertSame(AgentLoopState.TOOL_STOP, result.requestedAgentLoopState());
		assertTrue(result.response().success());
		assertEquals("Need clarification", result.response().message());
	}

	@Test
	void shouldReturnContinueResponse_whenSubAgentReturnsAgentStop()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("test-agent")
		                                     .subagentAllowed(true)
		                                     .build();
		final AgentInstanceEntity instance = AgentInstanceEntity.builder()
		                                                        .id(UUID.randomUUID())
		                                                        .build();
		final StandardMsg userMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.USER)
		                                       .content("Do something useful")
		                                       .build();
		final AgentInstanceOutput output = new AgentInstanceOutput(
				sessionData.sessionId(), instance.getId(), "Done", null, AgentLoopState.AGENT_STOP);

		when(agentService.getByName("test-agent")).thenReturn(agent);
		when(agentInstanceService.create(any())).thenReturn(instance);
		when(messageService.toUserMessageContent("Do something useful")).thenReturn(userMsg);
		when(agentRunnerService.runAsync(any(InstanceExecutionCtx.class)))
				.thenReturn(CompletableFuture.completedFuture(output));

		// when
		final ToolCallResponse result = tool.run(params, sessionData);

		// then
		assertFalse(result.isToolStop());
		assertSame(AgentLoopState.TOOL_CONTINUE, result.requestedAgentLoopState());
	}
}
