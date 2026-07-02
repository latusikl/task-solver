package pl.latusikl.tasksolver.agent.converter;

import java.util.List;
import java.util.Set;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.repository.AgentRepository;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;

@Component
@RequiredArgsConstructor
public class AgentDefinitionToAgentEntityConverter implements Converter<AgentDefinitionDto, AgentEntity>
{
	private final AgentRepository agentRepository;
	private final ToolRegistry toolRegistry;

	@Override
	public AgentEntity convert(final AgentDefinitionDto definition)
	{
		validateUniqueAgentName(definition.name());
		validateToolNames(definition.toolNames());

		return AgentEntity.builder()
		                  .name(definition.name())
		                  .shortDescription(definition.shortDescription())
		                  .systemPrompt(definition.systemPromptFile())
		                  .toolNames(definition.toolNames())
		                  .aiModel(definition.aiModel())
		                  .operationsLimit(definition.operationsLimit())
		                  .subagentAllowed(Boolean.TRUE.equals(definition.subagentAllowed()))
		                  .build();
	}

	private void validateUniqueAgentName(final String name)
	{
		if (agentRepository.existsByName(name))
		{
			throw new AgentDefinitionInvalidException("Agent with name already exists: " + name);
		}
	}

	private void validateToolNames(final List<String> toolNames)
	{
		if (toolNames == null || toolNames.isEmpty())
		{
			return;
		}

		final Set<String> registeredTools = toolRegistry.getRegisteredToolNames();
		final List<String> unknownTools = toolNames.stream()
		                                           .filter(name -> !registeredTools.contains(name))
		                                           .toList();

		if (!unknownTools.isEmpty())
		{
			throw new AgentDefinitionInvalidException("Unknown tools: " + unknownTools);
		}
	}
}
