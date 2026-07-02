package pl.latusikl.tasksolver.agent.converter;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreateDtoWithAgent;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;

@Component
public class EnhancedAgInDtoToAgInEntityConverter implements Converter<AgentInstanceCreateDtoWithAgent, AgentInstanceEntity>
{
	@Override
	public AgentInstanceEntity convert(final AgentInstanceCreateDtoWithAgent source)
	{
		final var userInput = source.userInput();
		return AgentInstanceEntity.builder()
		                          .sessionId(userInput.sessionId())
		                          .agentId(source.agent().getId())
		                          .agentName(source.agent().getName())
		                          .state(AgentInstanceState.NEW)
		                          .systemPrompt(source.agent().getSystemPrompt())
		                          .isOrchestrator(Boolean.TRUE.equals(userInput.isOrchestrator()))
		                          .build();
	}
}
