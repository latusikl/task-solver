package pl.latusikl.tasksolver.multimodal;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.web.client.RestClientResponseException;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.dto.stt.AudioInput;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionRequest;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionResponse;
import pl.latusikl.tasksolver.logging.AuditLogger;

@Slf4j
@Service
public class SpeechToTextService
{
	private final AiClient aiClient;
	private final String transcriptionModel;
	private final AuditLogger auditLogger;

	public SpeechToTextService(final AiClient aiClient, @Value("${ai.stt-model}") final String transcriptionModel,
	                           final AuditLogger auditLogger)
	{
		this.aiClient = aiClient;
		this.transcriptionModel = transcriptionModel;
		this.auditLogger = auditLogger;
	}

	public String transcribe(final String base64Recording, final MimeType mimeType, final UUID sessionId)
	{
		try
		{
			final var transcriptionRequest = TranscriptionRequest.builder()
			                                                     .model(transcriptionModel)
			                                                     .inputAudio(AudioInput.builder()
			                                                                           .data(base64Recording)
			                                                                           .format(convertMimeToFormat(mimeType))
			                                                                           .build())
			                                                     .build();
			final ResponseEntity<TranscriptionResponse> response = aiClient.sendTranscription(transcriptionRequest, sessionId);
			final String transcriptResult = getText(response);
			auditLogger.speechTranscribe(sessionId, transcriptResult);
			return transcriptResult;

		}
		catch (final RestClientResponseException e)
		{
			throw new MultimodalServiceException("Unable to create a transcript for the recording.", e);
		}
	}

	private static String getText(final ResponseEntity<TranscriptionResponse> response)
	{
		if (response == null || response.getBody() == null)
		{
			throw new MultimodalServiceException("No transcription content received.");
		}
		return response.getBody().text();
	}

	private String convertMimeToFormat(final MimeType mimeType)
	{
		if (!mimeType.getType().equals("audio"))
		{
			throw new MultimodalServiceException("Invalid mime type only audio type is supported!");
		}
		return mimeType.getSubtype();
	}

}
