package pl.latusikl.tasksolver.multimodal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.dto.tts.SpeechRequest;
import pl.latusikl.tasksolver.logging.AuditLogger;

@Slf4j
@Service
public class TextToSpeechService
{
	private static final String MP3_FORMAT = "mp3";
	private final AiClient aiClient;
	private final String ttsModel;
	private final String ttsVoice;
	private final boolean saveToFile;
	private final AuditLogger auditLogger;

	public TextToSpeechService(final AiClient aiClient,
	                           @Value("${ai.tts-model}") final String ttsModel,
	                           @Value("${ai.tts-voice}") final String ttsVoice,
	                           @Value("${ai.tts.save-to-file:false}") final boolean saveToFile,
	                           final AuditLogger auditLogger)
	{
		this.aiClient = aiClient;
		this.ttsModel = ttsModel;
		this.ttsVoice = ttsVoice;
		this.saveToFile = saveToFile;
		this.auditLogger = auditLogger;
	}

	public byte[] synthesize(final String text, final UUID sessionId)
	{
		try
		{
			auditLogger.textToSpeechCalled(text,sessionId);
			final SpeechRequest request = SpeechRequest.builder()
			                                           .model(ttsModel)
			                                           .input(text)
			                                           .voice(ttsVoice)
			                                           .responseFormat(MP3_FORMAT)
			                                           .build();

			final ResponseEntity<byte[]> response = aiClient.sendSpeech(request, sessionId);
			final byte[] audio = response.getBody();

			if (audio == null)
			{
				throw new MultimodalServiceException("No audio content received from TTS API.");
			}

			if (saveToFile)
			{
				saveToTempFile(audio);
			}

			return audio;
		}
		catch (final RestClientResponseException e)
		{
			throw new MultimodalServiceException("Unable to synthesize speech.", e);
		}
	}

	private void saveToTempFile(final byte[] audio)
	{
		try
		{
			final Path tmp = Files.createTempFile("tts-", ".mp3");
			Files.write(tmp, audio);
			log.info("TTS audio saved to: {}", tmp.toAbsolutePath());
		}
		catch (final IOException e)
		{
			log.warn("Failed to save TTS audio to temp file", e);
		}
	}
}
