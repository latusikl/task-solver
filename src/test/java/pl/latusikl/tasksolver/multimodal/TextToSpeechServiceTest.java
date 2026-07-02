package pl.latusikl.tasksolver.multimodal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpServerErrorException;

import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.dto.tts.SpeechRequest;
import pl.latusikl.tasksolver.logging.AuditLogger;

@ExtendWith(MockitoExtension.class)
class TextToSpeechServiceTest
{
	private static final String TTS_MODEL = "test-tts-model";
	private static final String TTS_VOICE = "alloy";
	private static final byte[] AUDIO_BYTES = new byte[]{ 1, 2, 3, 4, 5 };
	private static final String TEXT_INPUT = "Hello world";

	@Mock
	private AiClient aiClient;

	@Mock
	private AuditLogger auditLogger;

	@Test
	void shouldReturnAudioBytesWhenClientRespondsSuccessfully()
	{
		// given
		final TextToSpeechService service = buildService(false);
		final UUID sessionId = UUID.randomUUID();
		stubAiResponse(AUDIO_BYTES);

		// when
		final byte[] result = service.synthesize(TEXT_INPUT, sessionId);

		// then
		assertThat(result).isEqualTo(AUDIO_BYTES);
	}

	@Test
	void shouldSendRequestWithConfiguredModelVoiceAndMp3Format()
	{
		// given
		final TextToSpeechService service = buildService(false);
		final UUID sessionId = UUID.randomUUID();
		stubAiResponse(AUDIO_BYTES);

		// when
		service.synthesize(TEXT_INPUT, sessionId);

		// then
		final SpeechRequest captured = captureRequest();
		assertThat(captured.model()).isEqualTo(TTS_MODEL);
		assertThat(captured.voice()).isEqualTo(TTS_VOICE);
		assertThat(captured.input()).isEqualTo(TEXT_INPUT);
		assertThat(captured.responseFormat()).isEqualTo("mp3");
	}

	@Test
	void shouldSaveToTempFileWhenSaveToFileIsTrue() throws Exception
	{
		// given
		final TextToSpeechService service = buildService(true);
		final UUID sessionId = UUID.randomUUID();
		stubAiResponse(AUDIO_BYTES);

		// when
		service.synthesize(TEXT_INPUT, sessionId);

		// then — verify a file with the audio content was created in the system temp dir
		final Path tmpDir = Path.of(System.getProperty("java.io.tmpdir"));
		final boolean fileExists = Files.list(tmpDir)
		                                .filter(p -> p.getFileName().toString().startsWith("tts-") &&
				                                p.getFileName().toString().endsWith(".mp3"))
		                                .anyMatch(p -> {
			                                try
			                                {
				                                return Files.readAllBytes(p).length > 0;
			                                }
			                                catch (final Exception e)
			                                {
				                                return false;
			                                }
		                                });
		assertThat(fileExists).isTrue();
	}

	@Test
	void shouldNotSaveFileWhenSaveToFileIsFalse() throws Exception
	{
		// given
		final TextToSpeechService service = buildService(false);
		final UUID sessionId = UUID.randomUUID();
		stubAiResponse(AUDIO_BYTES);
		final long fileCountBefore = countTtsTempFiles();

		// when
		service.synthesize(TEXT_INPUT, sessionId);

		// then
		assertThat(countTtsTempFiles()).isEqualTo(fileCountBefore);
	}

	@Test
	void shouldThrowMultimodalServiceExceptionWhenClientThrowsRestClientResponseException()
	{
		// given
		final TextToSpeechService service = buildService(false);
		final UUID sessionId = UUID.randomUUID();
		final HttpServerErrorException underlying = HttpServerErrorException.create(
				HttpStatus.INTERNAL_SERVER_ERROR, "Boom", null, null, null);
		when(aiClient.sendSpeech(any(SpeechRequest.class), any(UUID.class))).thenThrow(underlying);

		// when / then
		assertThatThrownBy(() -> service.synthesize(TEXT_INPUT, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("Unable to synthesize speech")
				.hasCause(underlying);
	}

	@Test
	void shouldThrowMultimodalServiceExceptionWhenResponseBodyIsNull()
	{
		// given
		final TextToSpeechService service = buildService(false);
		final UUID sessionId = UUID.randomUUID();
		when(aiClient.sendSpeech(any(SpeechRequest.class), any(UUID.class))).thenReturn(ResponseEntity.ok(null));

		// when / then
		assertThatThrownBy(() -> service.synthesize(TEXT_INPUT, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("No audio content received");
	}

	private TextToSpeechService buildService(final boolean saveToFile)
	{
		return new TextToSpeechService(aiClient, TTS_MODEL, TTS_VOICE, saveToFile, auditLogger);
	}

	private void stubAiResponse(final byte[] bytes)
	{
		when(aiClient.sendSpeech(any(SpeechRequest.class), any(UUID.class))).thenReturn(ResponseEntity.ok(bytes));
	}

	private SpeechRequest captureRequest()
	{
		final ArgumentCaptor<SpeechRequest> captor = ArgumentCaptor.forClass(SpeechRequest.class);
		verify(aiClient).sendSpeech(captor.capture(), any(UUID.class));
		return captor.getValue();
	}

	private long countTtsTempFiles() throws Exception
	{
		return Files.list(Path.of(System.getProperty("java.io.tmpdir")))
		            .filter(p -> p.getFileName().toString().startsWith("tts-") &&
				            p.getFileName().toString().endsWith(".mp3"))
		            .count();
	}
}
