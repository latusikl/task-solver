package pl.latusikl.tasksolver.agent.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentResponse(
		UUID id,
		String name,
		@JsonProperty("short_description") String shortDescription,
		@JsonProperty("tool_names") List<String> toolNames,
		@JsonProperty("ai_model") String aiModel,
		@JsonProperty("operations_limit") Integer operationsLimit,
		@JsonProperty("created_at") Instant createdAt)
{
}
