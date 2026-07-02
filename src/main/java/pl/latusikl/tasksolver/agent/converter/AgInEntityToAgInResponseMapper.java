package pl.latusikl.tasksolver.agent.converter;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceResponse;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.service.AgentService;

@Component
@RequiredArgsConstructor
public class AgInEntityToAgInResponseMapper
{
	private final AgentService agentService;

	public AgentInstanceResponse convert(final AgentInstanceEntity source)
	{
		return AgentInstanceResponse.builder()
		                            .id(source.getId())
		                            .sessionId(source.getSessionId())
		                            .agentId(source.getAgentId())
		                            .agentName(agentService.getAgentName(source.getAgentId()))
		                            .isOrchestrator(source.isOrchestrator())
		                            .state(source.getState())
		                            .toolCallsCounter(source.getToolCallsCounter())
		                            .finishReason(source.getFinishReason())
		                            .createdAt(source.getCreatedAt())
		                            .build();
	}
}
