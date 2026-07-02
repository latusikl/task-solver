package pl.latusikl.tasksolver.aiclient.dto.stt;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TranscriptionResponse(
		String text,
		TranscriptionUsage usage)
{
}
