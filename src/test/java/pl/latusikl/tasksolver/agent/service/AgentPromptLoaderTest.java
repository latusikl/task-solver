package pl.latusikl.tasksolver.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;

@ExtendWith(MockitoExtension.class)
class AgentPromptLoaderTest
{
	@Mock
	private ResourceLoader resourceLoader;

	@Mock
	private Resource resource;

	private AgentPromptLoader agentPromptLoader;

	@BeforeEach
	void setUp()
	{
		agentPromptLoader = new AgentPromptLoader(resourceLoader);
	}

	@Test
	void shouldLoadPromptContent_whenFileExists() throws IOException
	{
		// given
		final String fileName = "test-prompt.md";
		final String expectedContent = "Test prompt content";

		when(resourceLoader.getResource("classpath:agents/" + fileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(true);
		when(resource.getContentAsString(StandardCharsets.UTF_8)).thenReturn(expectedContent);

		// when
		final String result = agentPromptLoader.loadPromptContent(fileName);

		// then
		assertEquals(expectedContent, result);
	}

	@Test
	void shouldThrowException_whenFileDoesNotExist()
	{
		// given
		final String fileName = "non-existent.md";

		when(resourceLoader.getResource("classpath:agents/" + fileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(false);

		// when & then
		final AgentDefinitionInvalidException exception = assertThrows(
				AgentDefinitionInvalidException.class,
				() -> agentPromptLoader.loadPromptContent(fileName)
		);

		assertTrue(exception.getMessage().contains("not found"));
		assertTrue(exception.getMessage().contains(fileName));
	}

	@Test
	void shouldThrowException_whenIOExceptionOccurs() throws IOException
	{
		// given
		final String fileName = "error-prompt.md";

		when(resourceLoader.getResource("classpath:agents/" + fileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(true);
		when(resource.getContentAsString(StandardCharsets.UTF_8)).thenThrow(new IOException("Read error"));

		// when & then
		final AgentDefinitionInvalidException exception = assertThrows(
				AgentDefinitionInvalidException.class,
				() -> agentPromptLoader.loadPromptContent(fileName)
		);

		assertTrue(exception.getMessage().contains("Failed to read"));
		assertTrue(exception.getMessage().contains(fileName));
	}

	@Test
	void shouldHandleEmptyPromptFile() throws IOException
	{
		// given
		final String fileName = "empty-prompt.md";

		when(resourceLoader.getResource("classpath:agents/" + fileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(true);
		when(resource.getContentAsString(StandardCharsets.UTF_8)).thenReturn("");

		// when
		final String result = agentPromptLoader.loadPromptContent(fileName);

		// then
		assertEquals("", result);
	}

	@Test
	void shouldLoadMultilinePromptContent() throws IOException
	{
		// given
		final String fileName = "multiline-prompt.md";
		final String expectedContent = """
				You are a helpful assistant.
				
				Follow these rules:
				1. Be concise
				2. Be accurate
				""";

		when(resourceLoader.getResource("classpath:agents/" + fileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(true);
		when(resource.getContentAsString(StandardCharsets.UTF_8)).thenReturn(expectedContent);

		// when
		final String result = agentPromptLoader.loadPromptContent(fileName);

		// then
		assertEquals(expectedContent, result);
	}

	@Test
	void shouldLoadPromptContent_whenUsingConvention_resolvesAgentNameToFile() throws IOException
	{
		// given
		final String agentName = "investigator-agent";
		final String expectedFileName = "investigator-agent-prompt.md";
		final String expectedContent = "Investigator system prompt body";

		when(resourceLoader.getResource("classpath:agents/" + expectedFileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(true);
		when(resource.getContentAsString(StandardCharsets.UTF_8)).thenReturn(expectedContent);

		// when
		final String result = agentPromptLoader.loadPromptContentByConvention(agentName);

		// then
		assertEquals(expectedContent, result);
	}

	@Test
	void shouldThrowException_whenConventionalFileDoesNotExist()
	{
		// given
		final String agentName = "missing-agent";
		final String expectedFileName = "missing-agent-prompt.md";

		when(resourceLoader.getResource("classpath:agents/" + expectedFileName)).thenReturn(resource);
		when(resource.exists()).thenReturn(false);

		// when & then
		final AgentDefinitionInvalidException exception = assertThrows(
				AgentDefinitionInvalidException.class,
				() -> agentPromptLoader.loadPromptContentByConvention(agentName)
		);

		assertTrue(exception.getMessage().contains("not found"));
		assertTrue(exception.getMessage().contains(expectedFileName));
	}
}
