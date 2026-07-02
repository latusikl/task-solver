package pl.latusikl.tasksolver.agent.dto;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentInstanceResponse(
		UUID id,
		@JsonProperty("session_id") UUID sessionId,
		@JsonProperty("agent_id") UUID agentId,
		@JsonProperty("agent_name") String agentName,
		@JsonProperty("is_orchestrator") Boolean isOrchestrator,
		AgentInstanceState state,
		@JsonProperty("initial_prompt") String initialPrompt,
		@JsonProperty("tool_calls_counter") Integer toolCallsCounter,
		@JsonProperty("last_message") String lastMessage,
		@JsonProperty("finish_reason") String finishReason,
		@JsonProperty("created_at") Instant createdAt)
{
}
