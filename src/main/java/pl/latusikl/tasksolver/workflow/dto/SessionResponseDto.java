package pl.latusikl.tasksolver.workflow.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;

@Builder
public record SessionResponseDto(
		@JsonProperty("session_id") UUID sessionId,
		@JsonProperty("agent_instance_id") UUID agentInstanceId,
		@JsonProperty("agent_name") String agentName
)
{
}
