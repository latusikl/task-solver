package pl.latusikl.tasksolver.aiclient.dto.stt;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TranscriptionUsage(
		Double seconds,
		@JsonProperty("total_tokens") Integer totalTokens,
		@JsonProperty("input_tokens") Integer inputTokens,
		@JsonProperty("output_tokens") Integer outputTokens,
		Double cost)
{
}
