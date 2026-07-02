package pl.latusikl.tasksolver.aiclient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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

import pl.latusikl.tasksolver.aiclient.dto.tts.SpeechRequest;
import pl.latusikl.tasksolver.common.service.JsonSchemaGenerator;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;

@ExtendWith(MockitoExtension.class)
class AiClientSpeechTest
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

	private static SpeechRequest buildRequest()
	{
		return SpeechRequest.builder()
		                    .model("openai/gpt-4o-mini-tts")
		                    .input("Hello world")
		                    .voice("alloy")
		                    .responseFormat("mp3")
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
	void shouldReturnAudioBytesOnSuccess()
	{
		// given
		final byte[] audioBytes = new byte[]{ 1, 2, 3 };
		when(responseSpec.toEntity(byte[].class)).thenReturn(ResponseEntity.ok(audioBytes));

		// when
		final ResponseEntity<byte[]> result = aiClient.sendSpeech(buildRequest(), UUID.randomUUID());

		// then
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(result.getBody()).isEqualTo(audioBytes);
	}

	@Test
	void shouldRetryOnServerError()
	{
		// given
		final byte[] audioBytes = new byte[]{ 1, 2, 3 };
		when(responseSpec.toEntity(byte[].class))
				.thenThrow(HttpServerErrorException.ServiceUnavailable.class)
				.thenReturn(ResponseEntity.ok(audioBytes));

		// when
		final ResponseEntity<byte[]> result = aiClient.sendSpeech(buildRequest(), UUID.randomUUID());

		// then
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(responseSpec, times(2)).toEntity(byte[].class);
	}

	@Test
	void shouldRetryOnTooManyRequests()
	{
		// given
		final byte[] audioBytes = new byte[]{ 1, 2, 3 };
		when(responseSpec.toEntity(byte[].class))
				.thenThrow(HttpClientErrorException.TooManyRequests.class)
				.thenReturn(ResponseEntity.ok(audioBytes));

		// when
		final ResponseEntity<byte[]> result = aiClient.sendSpeech(buildRequest(), UUID.randomUUID());

		// then
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(responseSpec, times(2)).toEntity(byte[].class);
	}

	@Test
	void shouldNotRetryOnClientError()
	{
		// given
		when(responseSpec.toEntity(byte[].class)).thenThrow(HttpClientErrorException.BadRequest.class);

		final SpeechRequest request = buildRequest();

		// when / then
		assertThatThrownBy(() -> aiClient.sendSpeech(request, UUID.randomUUID()))
				.isInstanceOf(HttpClientErrorException.BadRequest.class);

		verify(responseSpec, times(1)).toEntity(byte[].class);
	}
}
