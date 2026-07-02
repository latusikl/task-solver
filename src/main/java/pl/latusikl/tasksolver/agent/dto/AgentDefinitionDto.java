package pl.latusikl.tasksolver.agent.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentDefinitionDto(
		@NotEmpty String name,
		@JsonProperty("short_description") @NotBlank String shortDescription,
		@JsonProperty("system_prompt_file") String systemPromptFile,
		@JsonProperty("tool_names") @NotNull List<@NotBlank String> toolNames,
		@JsonProperty("ai_model") @NotBlank String aiModel,
		@JsonProperty("operations_limit") @Min(0) @Max(5000) Integer operationsLimit,
		@JsonProperty("subagent_allowed") Boolean subagentAllowed)
{
}
