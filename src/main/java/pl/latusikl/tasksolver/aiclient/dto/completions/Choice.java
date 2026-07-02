package pl.latusikl.tasksolver.aiclient.dto.completions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Choice(
		Integer index,
		StandardMsg message,
		@JsonProperty("finish_reason") String finishReason)
{
}
