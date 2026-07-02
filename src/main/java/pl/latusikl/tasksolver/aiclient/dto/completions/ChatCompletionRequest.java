package pl.latusikl.tasksolver.aiclient.dto.completions;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatCompletionRequest(
		String model,
		@JsonProperty("session_id") UUID sessionId, //https://openrouter.ai/docs/guides/best-practices/prompt-caching
		List<BaseMsg> messages,
		List<ToolDefinition> tools,
		Double temperature,
		@JsonProperty("max_tokens") Integer maxTokens,
		@JsonProperty("response_format") ResponseFormat responseFormat)
{
}
