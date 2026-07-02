package pl.latusikl.tasksolver.agent.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreateDtoWithAgent;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreationDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;

class EnhancedAgentInstanceDtoToAgentInstanceEntityConverterTest
{
	private EnhancedAgInDtoToAgInEntityConverter converter;

	private UUID sessionId;
	private UUID agentId;
	private AgentEntity agent;

	@BeforeEach
	void setUp()
	{
		converter = new EnhancedAgInDtoToAgInEntityConverter();
		sessionId = UUID.randomUUID();
		agentId = UUID.randomUUID();

		agent = AgentEntity.builder()
		                   .id(agentId)
		                   .name("test-agent")
		                   .shortDescription("desc")
		                   .systemPrompt("You are an agent")
		                   .toolNames(List.of())
		                   .aiModel("model")
		                   .operationsLimit(10)
		                   .build();
	}

	@Test
	void shouldConvertToAgentInstanceEntity()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .sessionId(sessionId)
		                                        .agentId(agentId)
		                                        .isOrchestrator(false)
		                                        .build();

		final AgentInstanceEntity result = converter.convert(new AgentInstanceCreateDtoWithAgent(dto, agent));

		assertNotNull(result);
		assertEquals(AgentInstanceState.NEW, result.getState());
		assertEquals(sessionId, result.getSessionId());
		assertEquals(agentId, result.getAgentId());
		assertEquals("You are an agent", result.getSystemPrompt());
		assertFalse(result.isOrchestrator());
	}

	@Test
	void shouldSetOrchestratorFlagCorrectly()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .sessionId(sessionId)
		                                        .agentId(agentId)
		                                        .isOrchestrator(true)
		                                        .build();

		final AgentInstanceEntity result = converter.convert(new AgentInstanceCreateDtoWithAgent(dto, agent));

		assertNotNull(result);
		assertTrue(result.isOrchestrator());
	}

	@Test
	void shouldDefaultOrchestratorToFalse_whenNull()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .sessionId(sessionId)
		                                        .agentId(agentId)
		                                        .build();

		final AgentInstanceEntity result = converter.convert(new AgentInstanceCreateDtoWithAgent(dto, agent));

		assertNotNull(result);
		assertFalse(result.isOrchestrator());
	}
}
