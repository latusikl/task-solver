package pl.latusikl.tasksolver.stats.converter;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.stats.dto.ApiTokenStatisticsResponse;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;

@Component
public class SessionTokenStatisticsEntityToResponseConverter
		implements Converter<SessionTokenStatisticsEntity, ApiTokenStatisticsResponse>
{
	@Override
	public ApiTokenStatisticsResponse convert(final SessionTokenStatisticsEntity source)
	{
		return ApiTokenStatisticsResponse.builder()
		                                 .sessionId(source.getSessionId())
		                                 .totalInputTokens(source.getTotalInputTokens())
		                                 .totalOutputTokens(source.getTotalOutputTokens())
		                                 .totalTokens(source.getTotalTokens())
		                                 .apiCallCount(source.getApiCallCount())
		                                 .build();
	}
}
