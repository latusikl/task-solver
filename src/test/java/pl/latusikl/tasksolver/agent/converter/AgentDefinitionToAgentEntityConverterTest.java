package pl.latusikl.tasksolver.agent.converter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.repository.AgentRepository;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;

@ExtendWith(MockitoExtension.class)
class AgentDefinitionToAgentEntityConverterTest
{
	@Mock
	private AgentRepository agentRepository;

	@Mock
	private ToolRegistry toolRegistry;

	@InjectMocks
	private AgentDefinitionToAgentEntityConverter converter;

	@BeforeEach
	void setUp()
	{
		when(agentRepository.existsByName(any())).thenReturn(false);
		when(toolRegistry.getRegisteredToolNames()).thenReturn(Set.of("tool1"));
	}

	@Test
	void shouldSetSubagentAllowedTrue_whenDefinedInDto()
	{
		final var dto = AgentDefinitionDto.builder()
		                                  .name("agent")
		                                  .shortDescription("desc")
		                                  .systemPromptFile("prompt.md")
		                                  .toolNames(List.of("tool1"))
		                                  .aiModel("model")
		                                  .operationsLimit(10)
		                                  .subagentAllowed(true)
		                                  .build();

		final AgentEntity result = converter.convert(dto);

		assertNotNull(result);
		assertTrue(result.getSubagentAllowed());
	}

	@Test
	void shouldDefaultSubagentAllowedToFalse_whenNullInDto()
	{
		final var dto = AgentDefinitionDto.builder()
		                                  .name("agent")
		                                  .shortDescription("desc")
		                                  .systemPromptFile("prompt.md")
		                                  .toolNames(List.of("tool1"))
		                                  .aiModel("model")
		                                  .operationsLimit(10)
		                                  .build();

		final AgentEntity result = converter.convert(dto);

		assertNotNull(result);
		assertFalse(result.getSubagentAllowed());
	}

	@Test
	void shouldDefaultSubagentAllowedToFalse_whenExplicitlyFalseInDto()
	{
		final var dto = AgentDefinitionDto.builder()
		                                  .name("agent")
		                                  .shortDescription("desc")
		                                  .systemPromptFile("prompt.md")
		                                  .toolNames(List.of("tool1"))
		                                  .aiModel("model")
		                                  .operationsLimit(10)
		                                  .subagentAllowed(false)
		                                  .build();

		final AgentEntity result = converter.convert(dto);

		assertNotNull(result);
		assertFalse(result.getSubagentAllowed());
	}
}
