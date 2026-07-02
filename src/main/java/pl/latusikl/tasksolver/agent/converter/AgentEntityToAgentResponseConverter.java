package pl.latusikl.tasksolver.agent.converter;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.agent.dto.AgentResponse;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;

@Component
public class AgentEntityToAgentResponseConverter implements Converter<AgentEntity, AgentResponse>
{
	@Override
	public AgentResponse convert(final AgentEntity source)
	{
		return AgentResponse.builder()
		                    .id(source.getId())
		                    .name(source.getName())
		                    .shortDescription(source.getShortDescription())
		                    .toolNames(source.getToolNames())
		                    .aiModel(source.getAiModel())
		                    .operationsLimit(source.getOperationsLimit())
		                    .createdAt(source.getCreatedAt())
		                    .build();
	}
}
