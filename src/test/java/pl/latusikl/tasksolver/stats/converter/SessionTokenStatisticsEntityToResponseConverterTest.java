package pl.latusikl.tasksolver.stats.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.stats.dto.ApiTokenStatisticsResponse;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;

class SessionTokenStatisticsEntityToResponseConverterTest
{
	private final SessionTokenStatisticsEntityToResponseConverter converter =
			new SessionTokenStatisticsEntityToResponseConverter();

	@Test
	void shouldMapAllFieldsWhenEntityIsFullyPopulated()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final SessionTokenStatisticsEntity entity = new SessionTokenStatisticsEntity(sessionId);
		entity.setTotalInputTokens(100);
		entity.setTotalOutputTokens(200);
		entity.setTotalTokens(300);
		entity.setApiCallCount(5);

		// when
		final ApiTokenStatisticsResponse response = converter.convert(entity);

		// then
		assertEquals(sessionId, response.sessionId());
		assertEquals(100, response.totalInputTokens());
		assertEquals(200, response.totalOutputTokens());
		assertEquals(300, response.totalTokens());
		assertEquals(5, response.apiCallCount());
	}

	@Test
	void shouldHandleZeroTokenCountsCorrectly()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final SessionTokenStatisticsEntity entity = new SessionTokenStatisticsEntity(sessionId);
		entity.setTotalInputTokens(0);
		entity.setTotalOutputTokens(0);
		entity.setTotalTokens(0);
		entity.setApiCallCount(0);

		// when
		final ApiTokenStatisticsResponse response = converter.convert(entity);

		// then
		assertEquals(0, response.totalInputTokens());
		assertEquals(0, response.totalOutputTokens());
		assertEquals(0, response.totalTokens());
		assertEquals(0, response.apiCallCount());
	}
}
