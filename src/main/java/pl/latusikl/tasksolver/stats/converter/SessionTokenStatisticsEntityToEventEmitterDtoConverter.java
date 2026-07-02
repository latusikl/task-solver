package pl.latusikl.tasksolver.stats.converter;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.stats.dto.EventEmitterSessionStatsDto;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;

@Component
public class SessionTokenStatisticsEntityToEventEmitterDtoConverter
		implements Converter<SessionTokenStatisticsEntity, EventEmitterSessionStatsDto>
{
	@Override
	public EventEmitterSessionStatsDto convert(final SessionTokenStatisticsEntity source)
	{
		return new EventEmitterSessionStatsDto(source.getTotalInputTokens(),
				source.getTotalOutputTokens(),
				source.getTotalTokens(),
				source.getApiCallCount());
	}
}
