package pl.latusikl.tasksolver.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;

import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class AgentResourceLoaderTest
{
	@Mock
	private AgentPromptLoader promptLoader;

	@Mock
	private ResourcePatternResolver resourcePatternResolver;

	@Mock
	private JsonMapper jsonMapper;

	@Mock
	private Resource resource1;

	@Mock
	private Resource resource2;

	private AgentResourceLoader agentResourceLoader;

	@BeforeEach
	void setUp()
	{
		agentResourceLoader = new AgentResourceLoader(promptLoader, resourcePatternResolver, jsonMapper);
	}

	@Test
	void shouldReturnAllDefinitionsWhenJsonFilesExist() throws IOException
	{
		// given
		final AgentDefinitionDto dto1 = AgentDefinitionDto.builder()
		                                                  .name("agent-one")
		                                                  .shortDescription("First agent")
		                                                  .systemPromptFile("agent-one-prompt.md")
		                                                  .toolNames(List.of("tool1"))
		                                                  .aiModel("model-a")
		                                                  .operationsLimit(10)
		                                                  .build();
		final AgentDefinitionDto dto2 = AgentDefinitionDto.builder()
		                                                  .name("agent-two")
		                                                  .shortDescription("Second agent")
		                                                  .systemPromptFile("agent-two-prompt.md")
		                                                  .toolNames(List.of("tool2"))
		                                                  .aiModel("model-b")
		                                                  .operationsLimit(5)
		                                                  .build();
		when(resourcePatternResolver.getResources("classpath:agents/*.json"))
				.thenReturn(new Resource[]{ resource1, resource2 });
		when(resource1.getInputStream()).thenReturn(toStream("{}"));
		when(resource2.getInputStream()).thenReturn(toStream("{}"));
		when(jsonMapper.readValue(any(InputStream.class), eq(AgentDefinitionDto.class)))
				.thenReturn(dto1)
				.thenReturn(dto2);
		when(promptLoader.loadPromptContent("agent-one-prompt.md")).thenReturn("Prompt one");
		when(promptLoader.loadPromptContent("agent-two-prompt.md")).thenReturn("Prompt two");

		// when
		final List<AgentDefinitionDto> result = agentResourceLoader.readAgentsFromResources();

		// then
		assertThat(result).hasSize(2);
		assertThat(result.get(0).name()).isEqualTo("agent-one");
		assertThat(result.get(1).name()).isEqualTo("agent-two");
	}

	@Test
	void shouldReturnEmptyListWhenNoJsonFilesExist() throws IOException
	{
		// given
		when(resourcePatternResolver.getResources("classpath:agents/*.json"))
				.thenReturn(new Resource[]{});

		// when
		final List<AgentDefinitionDto> result = agentResourceLoader.readAgentsFromResources();

		// then
		assertThat(result).isEmpty();
	}

	@Test
	void shouldThrowExceptionWhenJsonIsMalformed() throws IOException
	{
		// given
		when(resourcePatternResolver.getResources("classpath:agents/*.json"))
				.thenReturn(new Resource[]{ resource1 });
		when(resource1.getInputStream()).thenReturn(toStream("{bad json}"));
		when(jsonMapper.readValue(any(InputStream.class), eq(AgentDefinitionDto.class)))
				.thenThrow(new StreamReadException("Unexpected token"));

		// when / then
		assertThatThrownBy(() -> agentResourceLoader.readAgentsFromResources())
				.isInstanceOf(AgentDefinitionInvalidException.class);
	}

	@Test
	void shouldUseConventionalPromptLoadingWhenSystemPromptFileIsNull() throws IOException
	{
		// given
		final AgentDefinitionDto dtoWithoutPromptFile = AgentDefinitionDto.builder()
		                                                                  .name("convention-agent")
		                                                                  .shortDescription("Uses convention")
		                                                                  .systemPromptFile(null)
		                                                                  .toolNames(List.of())
		                                                                  .aiModel("model-x")
		                                                                  .operationsLimit(3)
		                                                                  .build();
		when(resourcePatternResolver.getResources("classpath:agents/*.json"))
				.thenReturn(new Resource[]{ resource1 });
		when(resource1.getInputStream()).thenReturn(toStream("{}"));
		when(jsonMapper.readValue(any(InputStream.class), eq(AgentDefinitionDto.class)))
				.thenReturn(dtoWithoutPromptFile);
		when(promptLoader.loadPromptContentByConvention("convention-agent")).thenReturn("Convention prompt");

		// when
		agentResourceLoader.readAgentsFromResources();

		// then
		verify(promptLoader).loadPromptContentByConvention("convention-agent");
	}

	@Test
	void shouldUseExplicitPromptFileWhenSystemPromptFileIsSet() throws IOException
	{
		// given
		final AgentDefinitionDto dtoWithExplicitFile = AgentDefinitionDto.builder()
		                                                                 .name("explicit-agent")
		                                                                 .shortDescription("Uses explicit file")
		                                                                 .systemPromptFile("explicit-prompt.md")
		                                                                 .toolNames(List.of())
		                                                                 .aiModel("model-y")
		                                                                 .operationsLimit(7)
		                                                                 .build();
		when(resourcePatternResolver.getResources("classpath:agents/*.json"))
				.thenReturn(new Resource[]{ resource1 });
		when(resource1.getInputStream()).thenReturn(toStream("{}"));
		when(jsonMapper.readValue(any(InputStream.class), eq(AgentDefinitionDto.class)))
				.thenReturn(dtoWithExplicitFile);
		when(promptLoader.loadPromptContent("explicit-prompt.md")).thenReturn("Explicit prompt content");

		// when
		agentResourceLoader.readAgentsFromResources();

		// then
		verify(promptLoader).loadPromptContent("explicit-prompt.md");
	}

	@Test
	void shouldThrowExceptionWhenResourcesCannotBeResolved() throws IOException
	{
		// given
		when(resourcePatternResolver.getResources("classpath:agents/*.json"))
				.thenThrow(new IOException("Directory not found"));

		// when / then
		assertThatThrownBy(() -> agentResourceLoader.readAgentsFromResources())
				.isInstanceOf(AgentDefinitionInvalidException.class);
	}

	private InputStream toStream(final String content)
	{
		return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
	}
}
