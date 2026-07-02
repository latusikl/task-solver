package pl.latusikl.tasksolver.aiclient.dto.tts;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SpeechRequest(
		String model,
		String input,
		String voice,
		@JsonProperty("response_format") String responseFormat,
		Double speed)
{
}
