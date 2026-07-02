package pl.latusikl.tasksolver.agent.service;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentResourceLoader
{
	private final AgentPromptLoader promptLoader;
	private final ResourcePatternResolver resourcePatternResolver;
	private final JsonMapper jsonMapper;

	public List<AgentDefinitionDto> readAgentsFromResources()
	{
		log.info("Loading agents from resources...");
		try
		{
			final Resource[] agentResourceFiles = resourcePatternResolver.getResources("classpath:agents/*.json");

			return Arrays.stream(agentResourceFiles)
			             .map(this::readAgent)
			             .toList();
		}
		catch (final IOException e)
		{
			throw new AgentDefinitionInvalidException("No agents directory found in resources or error reading agents: {}", e);
		}
	}

	private AgentDefinitionDto readAgent(final Resource resource)
	{
		try
		{
			final AgentDefinitionDto jsonAgentDefinition = jsonMapper.readValue(resource.getInputStream(), AgentDefinitionDto.class);
			return AgentDefinitionDto.builder()
			                         .name(jsonAgentDefinition.name())
			                         .shortDescription(jsonAgentDefinition.shortDescription())
			                         .systemPromptFile(loadPromptContent(jsonAgentDefinition))
			                         .toolNames(jsonAgentDefinition.toolNames())
			                         .aiModel(jsonAgentDefinition.aiModel())
			                         .operationsLimit(jsonAgentDefinition.operationsLimit())
			                         .subagentAllowed(jsonAgentDefinition.subagentAllowed())
			                         .build();

		}
		catch (final JacksonException | IOException e)
		{
			throw new AgentDefinitionInvalidException("Failed to load agent from resource: %s".formatted(resource.getFilename()), e);
		}
	}

	private String loadPromptContent(final AgentDefinitionDto definition)
	{
		final String explicitFileName = definition.systemPromptFile();
		if (explicitFileName != null && !explicitFileName.isBlank())
		{
			return promptLoader.loadPromptContent(explicitFileName);
		}
		return promptLoader.loadPromptContentByConvention(definition.name());
	}

}
