package pl.latusikl.tasksolver.agent.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record AgentInstanceCreationDto(
		@NotNull @JsonProperty("session_id") UUID sessionId,
		@NotNull @JsonProperty("agent_id") UUID agentId,
		@JsonProperty("is_orchestrator") Boolean isOrchestrator)
{
}
