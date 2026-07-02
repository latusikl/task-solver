package pl.latusikl.tasksolver.stats.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.stats.dto.EventEmitterSessionStatsDto;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;

class SessionTokenStatisticsEntityToEventEmitterDtoConverterTest
{
	private final SessionTokenStatisticsEntityToEventEmitterDtoConverter converter =
			new SessionTokenStatisticsEntityToEventEmitterDtoConverter();

	@Test
	void convert_mapsAllFields()
	{
		// given
		final SessionTokenStatisticsEntity entity = new SessionTokenStatisticsEntity(UUID.randomUUID());
		entity.setTotalInputTokens(100);
		entity.setTotalOutputTokens(200);
		entity.setTotalTokens(300);
		entity.setApiCallCount(5);

		// when
		final EventEmitterSessionStatsDto dto = converter.convert(entity);

		// then
		assertEquals(100, dto.totalInputTokens());
		assertEquals(200, dto.totalOutputTokens());
		assertEquals(300, dto.totalTokens());
		assertEquals(5, dto.apiCallCount());
	}
}
