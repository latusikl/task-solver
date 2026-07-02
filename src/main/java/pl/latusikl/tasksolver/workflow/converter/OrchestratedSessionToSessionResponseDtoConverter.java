package pl.latusikl.tasksolver.workflow.converter;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.dto.SessionResponseDto;

@Component
public class OrchestratedSessionToSessionResponseDtoConverter implements Converter<OrchestratedSession, SessionResponseDto>
{
	@Override
	public SessionResponseDto convert(final OrchestratedSession source)
	{
		return SessionResponseDto.builder()
		                         .sessionId(source.session().getId())
		                         .agentInstanceId(source.orchestrator().getId())
		                         .agentName(source.orchestrator().getAgentName())
		                         .build();
	}
}
