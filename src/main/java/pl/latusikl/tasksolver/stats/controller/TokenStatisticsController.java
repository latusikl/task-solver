package pl.latusikl.tasksolver.stats.controller;

import java.util.UUID;

import org.springframework.core.convert.ConversionService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.stats.dto.ApiTokenStatisticsResponse;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;

@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
@Validated
public class TokenStatisticsController
{
	private final SessionStatsService tokenStatisticsService;
	private final ConversionService conversionService;

	@GetMapping("/{sessionId}")
	public ResponseEntity<ApiTokenStatisticsResponse> getSessionStatistics(
			@PathVariable final UUID sessionId)
	{
		final var stats = tokenStatisticsService.getSessionStatistics(sessionId);
		return ResponseEntity.ok(conversionService.convert(stats, ApiTokenStatisticsResponse.class));
	}
}
