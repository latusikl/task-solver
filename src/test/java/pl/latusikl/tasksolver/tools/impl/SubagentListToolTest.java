package pl.latusikl.tasksolver.tools.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.subagents.SubagentListTool;

@ExtendWith(MockitoExtension.class)
class SubagentListToolTest
{
	@Mock
	private AgentService agentService;

	@Mock
	private ToolRegistry toolRegistry;

	@InjectMocks
	private SubagentListTool tool;

	private ToolCallContext sessionData;

	@BeforeEach
	void setUp()
	{
		sessionData = new ToolCallContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new LogEmitterContext(UUID.randomUUID()), "call-" + UUID.randomUUID());
	}

	@Test
	void run_returnsToolInfoWithNameAndDescription()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("worker-agent")
		                                     .shortDescription("A worker agent")
		                                     .subagentAllowed(true)
		                                     .toolNames(List.of("tool-alpha", "tool-beta"))
		                                     .build();

		when(agentService.getSubagentAllowed()).thenReturn(List.of(agent));
		when(toolRegistry.getDefinition("tool-alpha")).thenReturn(
				FunctionDefinition.builder().name("tool-alpha").description("Does alpha things").build());
		when(toolRegistry.getDefinition("tool-beta")).thenReturn(
				FunctionDefinition.builder().name("tool-beta").description("Does beta things").build());

		// when
		final ToolCallResponse result = tool.run(null, sessionData);

		// then
		assertTrue(result.response().success());
		final List<SubagentListTool.AgentInfo> data = (List<SubagentListTool.AgentInfo>) result.response().data();
		assertEquals(1, data.size());

		final SubagentListTool.AgentInfo agentInfo = data.getFirst();
		assertEquals("worker-agent", agentInfo.name());
		assertEquals("A worker agent", agentInfo.description());

		final List<SubagentListTool.ToolInfo> tools = agentInfo.allowedTools();
		assertEquals(2, tools.size());
		assertEquals("tool-alpha", tools.get(0).name());
		assertEquals("Does alpha things", tools.get(0).description());
		assertEquals("tool-beta", tools.get(1).name());
		assertEquals("Does beta things", tools.get(1).description());
	}

	@Test
	void run_returnsEmptyList_whenNoSubagentsAllowed()
	{
		// given
		when(agentService.getSubagentAllowed()).thenReturn(List.of());

		// when
		final ToolCallResponse result = tool.run(null, sessionData);

		// then
		assertTrue(result.response().success());
		final List<SubagentListTool.AgentInfo> data = (List<SubagentListTool.AgentInfo>) result.response().data();
		assertTrue(data.isEmpty());
	}

	@Test
	void run_returnsEmptyToolList_whenAgentHasNoTools()
	{
		// given
		final AgentEntity agent = AgentEntity.builder()
		                                     .id(UUID.randomUUID())
		                                     .name("idle-agent")
		                                     .shortDescription("An agent with no tools")
		                                     .subagentAllowed(true)
		                                     .toolNames(List.of())
		                                     .build();

		when(agentService.getSubagentAllowed()).thenReturn(List.of(agent));

		// when
		final ToolCallResponse result = tool.run(null, sessionData);

		// then
		assertTrue(result.response().success());
		final List<SubagentListTool.AgentInfo> data = (List<SubagentListTool.AgentInfo>) result.response().data();
		assertEquals(1, data.size());
		assertTrue(data.getFirst().allowedTools().isEmpty());
	}
}
