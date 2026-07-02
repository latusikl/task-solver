package pl.latusikl.tasksolver.workflow.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record SessionCreationRequestDto(@JsonProperty("orchestrator_name") @NotBlank String agentName)
{
}
