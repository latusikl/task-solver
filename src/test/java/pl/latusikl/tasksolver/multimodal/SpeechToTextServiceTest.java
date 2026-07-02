package pl.latusikl.tasksolver.multimodal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MimeType;
import org.springframework.web.client.HttpServerErrorException;

import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionRequest;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionResponse;
import pl.latusikl.tasksolver.logging.AuditLogger;

@ExtendWith(MockitoExtension.class)
class SpeechToTextServiceTest
{
	private static final String STT_MODEL = "test-stt-model";
	private static final String BASE64_AUDIO = "ZmFrZS1hdWRpby1ieXRlcw==";
	private static final MimeType AUDIO_MP3 = MimeType.valueOf("audio/mp3");
	private static final String TRANSCRIPT = "hello world";

	@Mock
	private AiClient aiClient;

	@Mock
	private AuditLogger auditLogger;

	private SpeechToTextService service;

	@BeforeEach
	void setUp()
	{
		service = new SpeechToTextService(aiClient, STT_MODEL, auditLogger);
	}

	@Test
	void shouldReturnTranscriptTextWhenAiClientRespondsSuccessfully()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithText(TRANSCRIPT);

		// when
		final String result = service.transcribe(BASE64_AUDIO, AUDIO_MP3, sessionId);

		// then
		assertThat(result).isEqualTo(TRANSCRIPT);
	}

	@Test
	void shouldSendRequestWithConfiguredModelAndAudioInputDerivedFromMime()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithText(TRANSCRIPT);

		// when
		service.transcribe(BASE64_AUDIO, AUDIO_MP3, sessionId);

		// then
		final TranscriptionRequest captured = captureRequest();
		assertThat(captured.model()).isEqualTo(STT_MODEL);
		assertThat(captured.inputAudio()).isNotNull();
		assertThat(captured.inputAudio().data()).isEqualTo(BASE64_AUDIO);
		assertThat(captured.inputAudio().format()).isEqualTo("mp3");
	}

	@Test
	void shouldPropagateSessionIdToAiClient()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithText(TRANSCRIPT);

		// when
		service.transcribe(BASE64_AUDIO, AUDIO_MP3, sessionId);

		// then
		verify(aiClient).sendTranscription(any(TranscriptionRequest.class), eq(sessionId));
	}

	@Test
	void shouldThrowMultimodalServiceExceptionWhenAiClientReturnsNullResponse()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(aiClient.sendTranscription(any(TranscriptionRequest.class), eq(sessionId))).thenReturn(null);

		// when / then
		assertThatThrownBy(() -> service.transcribe(BASE64_AUDIO, AUDIO_MP3, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("No transcription content received");
	}

	@Test
	void shouldThrowMultimodalServiceExceptionWhenResponseBodyIsNull()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(aiClient.sendTranscription(any(TranscriptionRequest.class), eq(sessionId)))
				.thenReturn(ResponseEntity.ok(null));

		// when / then
		assertThatThrownBy(() -> service.transcribe(BASE64_AUDIO, AUDIO_MP3, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("No transcription content received");
	}

	@Test
	void shouldThrowMultimodalServiceExceptionWhenMimeTypeIsNotAudio()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final MimeType nonAudio = MimeType.valueOf("image/png");

		// when / then
		assertThatThrownBy(() -> service.transcribe(BASE64_AUDIO, nonAudio, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("only audio type is supported");
		verifyNoInteractions(aiClient);
	}

	@Test
	void shouldThrowMultimodalServiceExceptionWithCauseWhenAiClientThrowsRestClientResponseException()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final HttpServerErrorException underlying = HttpServerErrorException.create(
				HttpStatus.INTERNAL_SERVER_ERROR, "Boom", null, null, null);
		when(aiClient.sendTranscription(any(TranscriptionRequest.class), eq(sessionId))).thenThrow(underlying);

		// when / then
		assertThatThrownBy(() -> service.transcribe(BASE64_AUDIO, AUDIO_MP3, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("Unable to create a transcript")
				.hasCause(underlying);
	}

	private void stubAiResponseWithText(final String text)
	{
		final TranscriptionResponse body = new TranscriptionResponse(text, null);
		when(aiClient.sendTranscription(any(TranscriptionRequest.class), any()))
				.thenReturn(ResponseEntity.ok(body));
	}

	private TranscriptionRequest captureRequest()
	{
		final ArgumentCaptor<TranscriptionRequest> captor = ArgumentCaptor.forClass(TranscriptionRequest.class);
		verify(aiClient).sendTranscription(captor.capture(), any());
		return captor.getValue();
	}
}
