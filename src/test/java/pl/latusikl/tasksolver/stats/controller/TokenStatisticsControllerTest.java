package pl.latusikl.tasksolver.stats.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.latusikl.tasksolver.agent.converter.AgentDefinitionToAgentEntityConverter;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;
import pl.latusikl.tasksolver.stats.exception.TokenStatisticsNotFoundException;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;

@WebMvcTest(value = TokenStatisticsController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
class TokenStatisticsControllerTest
{
	@MockitoBean
	private SessionStatsService tokenStatisticsService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldReturnOkWhenSessionExistsAndStatsAreAvailable() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final SessionTokenStatisticsEntity entity = new SessionTokenStatisticsEntity(sessionId);
		entity.setTotalInputTokens(100);
		entity.setTotalOutputTokens(200);
		entity.setTotalTokens(300);
		entity.setApiCallCount(5);

		when(tokenStatisticsService.getSessionStatistics(sessionId)).thenReturn(entity);

		// when / then
		mockMvc.perform(get("/statistics/" + sessionId))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.sessionId").value(sessionId.toString()))
		       .andExpect(jsonPath("$.totalInputTokens").value(100))
		       .andExpect(jsonPath("$.totalOutputTokens").value(200))
		       .andExpect(jsonPath("$.totalTokens").value(300))
		       .andExpect(jsonPath("$.apiCallCount").value(5));
	}

	@Test
	void shouldReturn404WhenSessionIsNotFound() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();

		when(tokenStatisticsService.getSessionStatistics(sessionId))
				.thenThrow(new TokenStatisticsNotFoundException("Statistics not found for session: " + sessionId));

		// when / then
		mockMvc.perform(get("/statistics/" + sessionId))
		       .andExpect(status().isNotFound());
	}
}
