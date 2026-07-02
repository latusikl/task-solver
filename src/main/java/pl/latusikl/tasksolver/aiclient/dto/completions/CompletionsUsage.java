package pl.latusikl.tasksolver.aiclient.dto.completions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CompletionsUsage(
		@JsonProperty("prompt_tokens") Integer promptTokens,
		@JsonProperty("completion_tokens") Integer completionTokens,
		@JsonProperty("total_tokens") Integer totalTokens)
{
}
