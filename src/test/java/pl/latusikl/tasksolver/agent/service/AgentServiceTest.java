package pl.latusikl.tasksolver.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
import org.springframework.core.convert.ConversionService;

import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.agent.repository.AgentRepository;
import pl.latusikl.tasksolver.logging.AuditLogger;

@ExtendWith(MockitoExtension.class)
class AgentServiceTest
{
	@Mock
	private AgentRepository agentRepository;

	@Mock
	private ConversionService conversionService;

	@Mock
	private AgentResourceLoader agentResourceLoader;

	@Mock
	private AgentSystemPromptEnricher promptEnricher;

	@Mock
	private AuditLogger auditLogger;

	private AgentService agentService;

	private AgentDefinitionDto validDefinition;
	private AgentEntity existingAgent;

	@BeforeEach
	void setUp()
	{
		agentService = new AgentService(agentRepository, conversionService, agentResourceLoader, promptEnricher, false, auditLogger);

		validDefinition = AgentDefinitionDto.builder()
		                                    .name("test-agent")
		                                    .shortDescription("Test agent description")
		                                    .systemPromptFile("You are a test agent")
		                                    .toolNames(List.of("tool1", "tool2"))
		                                    .aiModel("test-model")
		                                    .operationsLimit(10)
		                                    .build();

		existingAgent = AgentEntity.builder()
		                           .id(UUID.randomUUID())
		                           .name("test-agent")
		                           .shortDescription("Test agent description")
		                           .systemPrompt("You are a test agent")
		                           .toolNames(List.of("tool1", "tool2"))
		                           .aiModel("test-model")
		                           .operationsLimit(10)
		                           .build();
	}

	@Test
	void shouldSaveAgent_whenToolNamesAreValid()
	{
		// given
		when(conversionService.convert(any(AgentDefinitionDto.class), eq(AgentEntity.class))).thenReturn(existingAgent);
		when(agentRepository.save(any(AgentEntity.class))).thenReturn(existingAgent);

		// when
		final AgentEntity result = agentService.createAgent(validDefinition);

		// then
		assertNotNull(result);
		assertEquals("test-agent", result.getName());
		verify(agentRepository).save(any(AgentEntity.class));
	}

	@Test
	void shouldThrowInvalidAgentDefinitionException_whenToolNamesAreInvalid()
	{
		// given
		when(conversionService.convert(any(AgentDefinitionDto.class), eq(AgentEntity.class)))
				.thenThrow(new AgentDefinitionInvalidException("Unknown tools: [tool1, tool2]"));

		// when & then
		assertThrows(AgentDefinitionInvalidException.class, () -> agentService.createAgent(validDefinition));
		verify(agentRepository, never()).save(any(AgentEntity.class));
	}

	@Test
	void shouldThrowException_whenAgentNameIsDuplicate()
	{
		// given
		when(conversionService.convert(any(AgentDefinitionDto.class), eq(AgentEntity.class)))
				.thenThrow(new AgentDefinitionInvalidException("Agent with name already exists: test-agent"));

		// when & then
		assertThrows(AgentDefinitionInvalidException.class, () -> agentService.createAgent(validDefinition));
		verify(agentRepository, never()).save(any(AgentEntity.class));
	}

	@Test
	void shouldReturnAgent_whenAgentExistsByName()
	{
		// given
		when(agentRepository.findByName("test-agent")).thenReturn(Optional.of(existingAgent));

		// when
		final AgentEntity result = agentService.getByName("test-agent");

		// then
		assertNotNull(result);
		assertEquals("test-agent", result.getName());
	}

	@Test
	void shouldThrowAgentNotFoundException_whenAgentDoesNotExist()
	{
		// given
		when(agentRepository.findByName("non-existent")).thenReturn(Optional.empty());

		// when & then
		assertThrows(AgentNotFoundException.class, () -> agentService.getByName("non-existent"));
	}

	@Test
	void shouldReturnAllAgents_whenGettingAllAgents()
	{
		// given
		final List<AgentEntity> agents = List.of(existingAgent);
		when(agentRepository.findAll()).thenReturn(agents);

		// when
		final List<AgentEntity> result = agentService.getAll();

		// then
		assertNotNull(result);
		assertEquals(1, result.size());
		assertEquals("test-agent", result.getFirst().getName());
	}

	@Test
	void shouldSaveAgentWithEmptyToolNames_whenToolNamesListIsEmpty()
	{
		// given
		final AgentDefinitionDto definitionWithNoTools = AgentDefinitionDto.builder()
		                                                                   .name("no-tools-agent")
		                                                                   .shortDescription("Agent without tools")
		                                                                   .systemPromptFile("System prompt")
		                                                                   .toolNames(List.of())
		                                                                   .aiModel("test-model")
		                                                                   .operationsLimit(5)
		                                                                   .build();

		final AgentEntity agentWithNoTools = AgentEntity.builder()
		                                                .id(UUID.randomUUID())
		                                                .name("no-tools-agent")
		                                                .shortDescription("Agent without tools")
		                                                .systemPrompt("System prompt")
		                                                .toolNames(List.of())
		                                                .aiModel("test-model")
		                                                .operationsLimit(5)
		                                                .build();

		when(conversionService.convert(any(AgentDefinitionDto.class), eq(AgentEntity.class))).thenReturn(agentWithNoTools);
		when(agentRepository.save(any(AgentEntity.class))).thenReturn(agentWithNoTools);

		// when
		final AgentEntity result = agentService.createAgent(definitionWithNoTools);

		// then
		assertNotNull(result);
		assertEquals("no-tools-agent", result.getName());
		assertTrue(result.getToolNames().isEmpty());
	}
}
