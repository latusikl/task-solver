package pl.latusikl.tasksolver.aiclient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import pl.latusikl.tasksolver.aiclient.dto.stt.AudioInput;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionRequest;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionResponse;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionUsage;
import pl.latusikl.tasksolver.common.service.JsonSchemaGenerator;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;

@ExtendWith(MockitoExtension.class)
class AiClientTranscriptionTest
{
	@Mock
	private RestClient.Builder restClientBuilder;

	@Mock
	private RestClient restClient;

	@Mock
	private RestClient.RequestBodyUriSpec requestBodyUriSpec;

	@Mock
	private RestClient.RequestBodySpec requestBodySpec;

	@Mock
	private RestClient.ResponseSpec responseSpec;

	@Mock
	private SessionStatsService tokenStatisticsService;

	@Mock
	private JsonSchemaGenerator jsonSchemaService;

	private AiClient aiClient;

	private static TranscriptionResponse okResponse()
	{
		return new TranscriptionResponse("hello world", new TranscriptionUsage(2.5, 10, 8, 2, 0.001));
	}

	private static TranscriptionRequest buildRequest()
	{
		return TranscriptionRequest.builder()
		                           .model("openai/whisper-1")
		                           .inputAudio(AudioInput.builder().data("base64data").format("mp3").build())
		                           .build();
	}

	@BeforeEach
	void setUp()
	{
		when(restClientBuilder.baseUrl(any(String.class))).thenReturn(restClientBuilder);
		when(restClientBuilder.defaultHeader(any(), any())).thenReturn(restClientBuilder);
		when(restClientBuilder.build()).thenReturn(restClient);

		when(restClient.post()).thenReturn(requestBodyUriSpec);
		when(requestBodyUriSpec.uri(any(String.class))).thenReturn(requestBodySpec);
		when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
		when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
		when(requestBodySpec.retrieve()).thenReturn(responseSpec);

		final RetryPolicy fastPolicy = RetryPolicy.builder()
		                                          .backOff(new FixedBackOff(0, 2))
		                                          .includes(HttpServerErrorException.class,
				                                          HttpClientErrorException.TooManyRequests.class)
		                                          .build();

		aiClient = new AiClient(restClientBuilder, "https://api.example.com", "test-key",
				tokenStatisticsService, jsonSchemaService, fastPolicy);
	}

	@Test
	void shouldReturnTranscriptionResponseOnSuccess()
	{
		// given
		final TranscriptionResponse body = okResponse();
		when(responseSpec.toEntity(TranscriptionResponse.class)).thenReturn(ResponseEntity.ok(body));

		// when
		final ResponseEntity<TranscriptionResponse> result = aiClient.sendTranscription(buildRequest(), UUID.randomUUID());

		// then
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(result.getBody()).isNotNull();
		assertThat(result.getBody().text()).isEqualTo("hello world");
	}

	@Test
	void shouldRetryOnServerError()
	{
		// given
		final TranscriptionResponse body = okResponse();
		when(responseSpec.toEntity(TranscriptionResponse.class))
				.thenThrow(HttpServerErrorException.ServiceUnavailable.class)
				.thenReturn(ResponseEntity.ok(body));

		// when
		final ResponseEntity<TranscriptionResponse> result = aiClient.sendTranscription(buildRequest(), UUID.randomUUID());

		// then
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(responseSpec, times(2)).toEntity(TranscriptionResponse.class);
	}

	@Test
	void shouldRetryOnTooManyRequests()
	{
		// given
		final TranscriptionResponse body = okResponse();
		when(responseSpec.toEntity(TranscriptionResponse.class))
				.thenThrow(HttpClientErrorException.TooManyRequests.class)
				.thenReturn(ResponseEntity.ok(body));

		// when
		final ResponseEntity<TranscriptionResponse> result = aiClient.sendTranscription(buildRequest(), UUID.randomUUID());

		// then
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(responseSpec, times(2)).toEntity(TranscriptionResponse.class);
	}

	@Test
	void shouldNotRetryOnClientError()
	{
		// given
		when(responseSpec.toEntity(TranscriptionResponse.class))
				.thenThrow(HttpClientErrorException.BadRequest.class);

		final TranscriptionRequest request = buildRequest();
		final UUID sessionId = UUID.randomUUID();

		// when / then
		assertThatThrownBy(() -> aiClient.sendTranscription(request, sessionId))
				.isInstanceOf(HttpClientErrorException.BadRequest.class);

		verify(responseSpec, times(1)).toEntity(TranscriptionResponse.class);
		verify(tokenStatisticsService, never()).recordApiUsage(any(), any(TranscriptionUsage.class));
	}

	@Test
	void shouldRecordTokenStatsAfterSuccessfulTranscription()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final TranscriptionUsage transcriptionUsage = new TranscriptionUsage(2.5, 10, 8, 2, 0.001);
		final TranscriptionResponse body = new TranscriptionResponse("hello", transcriptionUsage);
		when(responseSpec.toEntity(TranscriptionResponse.class)).thenReturn(ResponseEntity.ok(body));

		// when
		aiClient.sendTranscription(buildRequest(), sessionId);

		// then
		verify(tokenStatisticsService, times(1)).recordApiUsage(eq(sessionId), eq(transcriptionUsage));
	}

	@Test
	void shouldNotRecordTokenStatsWhenSessionIdIsNull()
	{
		// given
		final TranscriptionResponse body = okResponse();
		when(responseSpec.toEntity(TranscriptionResponse.class)).thenReturn(ResponseEntity.ok(body));

		// when
		aiClient.sendTranscription(buildRequest(), null);

		// then
		verify(tokenStatisticsService, never()).recordApiUsage(any(), any(TranscriptionUsage.class));
	}
}
