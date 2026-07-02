package pl.latusikl.tasksolver.aiclient.dto.stt;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TranscriptionRequest(
		String model,
		@JsonProperty("input_audio") AudioInput inputAudio,
		String language,
		Double temperature)
{
}
