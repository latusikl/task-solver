package pl.latusikl.tasksolver.agent.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentPromptLoader
{
	private static final String AGENTS_DIRECTORY = "classpath:agents/";
	private static final String PROMPT_FILE_SUFFIX = "-prompt.md";

	private final ResourceLoader resourceLoader;

	public String loadPromptContent(final String promptFileName)
	{
		final String resourcePath = AGENTS_DIRECTORY + promptFileName;

		try
		{
			final Resource promptResource = resourceLoader.getResource(resourcePath);

			if (!promptResource.exists())
			{
				throw new AgentDefinitionInvalidException("System prompt file not found: " + promptFileName);
			}

			return promptResource.getContentAsString(StandardCharsets.UTF_8);
		}
		catch (final IOException e)
		{
			throw new AgentDefinitionInvalidException(
					"Failed to read system prompt file '%s': %s".formatted(promptFileName, e.getMessage()));
		}
	}

	public String loadPromptContentByConvention(final String agentName)
	{
		return loadPromptContent(agentName + PROMPT_FILE_SUFFIX);
	}
}
