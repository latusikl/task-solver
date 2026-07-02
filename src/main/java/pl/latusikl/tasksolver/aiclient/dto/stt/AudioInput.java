package pl.latusikl.tasksolver.aiclient.dto.stt;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AudioInput(
		String data,
		String format)
{
}
