package pl.latusikl.tasksolver.aiclient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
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

import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionResponse;
import pl.latusikl.tasksolver.aiclient.dto.completions.CompletionsUsage;
import pl.latusikl.tasksolver.common.service.JsonSchemaGenerator;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;

@ExtendWith(MockitoExtension.class)
class AiClientRetryTest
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

	private static ChatCompletionResponse okResponse()
	{
		return new ChatCompletionResponse("id", "chat.completion", 0L, "model", List.of(), new CompletionsUsage(1, 1, 2));
	}

	private static ChatCompletionRequest buildRequest()
	{
		return ChatCompletionRequest.builder()
		                            .model("test-model")
		                            .messages(List.of(
				                            StandardMsg.builder()
				                                       .role(BaseMsg.Role.USER)
				                                       .content("hello")
				                                       .build()
		                            ))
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

		// 0ms delay, 2 retries → 3 total attempts
		final RetryPolicy fastPolicy = RetryPolicy.builder()
		                                          .backOff(new FixedBackOff(0, 2))
		                                          .includes(HttpServerErrorException.class,
				                                          HttpClientErrorException.TooManyRequests.class)
		                                          .build();

		aiClient = new AiClient(restClientBuilder, "https://api.example.com", "test-key",
				tokenStatisticsService, jsonSchemaService, fastPolicy);
	}

	@Test
	void shouldRetry_onHttp429_andSucceedOnSecondAttempt()
	{
		final ChatCompletionResponse body = okResponse();
		when(responseSpec.toEntity(ChatCompletionResponse.class))
				.thenThrow(HttpClientErrorException.TooManyRequests.class)
				.thenReturn(ResponseEntity.ok(body));

		final ResponseEntity<ChatCompletionResponse> result = aiClient.sendCompletion(buildRequest(), UUID.randomUUID());

		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(responseSpec, times(2)).toEntity(ChatCompletionResponse.class);
	}

	@Test
	void shouldRetry_onHttp5xx_andSucceedOnSecondAttempt()
	{
		final ChatCompletionResponse body = okResponse();
		when(responseSpec.toEntity(ChatCompletionResponse.class))
				.thenThrow(HttpServerErrorException.ServiceUnavailable.class)
				.thenReturn(ResponseEntity.ok(body));

		final ResponseEntity<ChatCompletionResponse> result = aiClient.sendCompletion(buildRequest(), UUID.randomUUID());

		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(responseSpec, times(2)).toEntity(ChatCompletionResponse.class);
	}

	@Test
	void shouldExhaustRetries_andThrow_onPersistent5xx()
	{
		when(responseSpec.toEntity(ChatCompletionResponse.class))
				.thenThrow(HttpServerErrorException.ServiceUnavailable.class);

		final ChatCompletionRequest request = buildRequest();
		final UUID sessionId = UUID.randomUUID();

		assertThatThrownBy(() -> aiClient.sendCompletion(request, sessionId))
				.isInstanceOf(HttpServerErrorException.class);

		verify(responseSpec, times(3)).toEntity(ChatCompletionResponse.class);
	}

	@Test
	void shouldNotRetry_on4xxOtherThan429()
	{
		when(responseSpec.toEntity(ChatCompletionResponse.class))
				.thenThrow(HttpClientErrorException.BadRequest.class);

		final ChatCompletionRequest request = buildRequest();
		final UUID sessionId = UUID.randomUUID();

		assertThatThrownBy(() -> aiClient.sendCompletion(request, sessionId))
				.isInstanceOf(HttpClientErrorException.BadRequest.class);

		verify(responseSpec, times(1)).toEntity(ChatCompletionResponse.class);
	}

	@Test
	void shouldRecordTokenUsage_onSuccess()
	{
		final UUID sessionId = UUID.randomUUID();
		final CompletionsUsage usage = new CompletionsUsage(10, 20, 30);
		final ChatCompletionResponse body = new ChatCompletionResponse("id", "chat.completion", 0L, "model", List.of(),
				usage);
		when(responseSpec.toEntity(ChatCompletionResponse.class)).thenReturn(ResponseEntity.ok(body));

		aiClient.sendCompletion(buildRequest(), sessionId);

		verify(tokenStatisticsService, times(1)).recordApiUsage(eq(sessionId), eq(usage));
	}

	@Test
	void shouldNotRecordTokenUsage_whenSessionIdIsNull()
	{
		final ChatCompletionResponse body = okResponse();
		when(responseSpec.toEntity(ChatCompletionResponse.class)).thenReturn(ResponseEntity.ok(body));

		aiClient.sendCompletion(buildRequest(), null);

		verify(tokenStatisticsService, never()).recordApiUsage(any(), any(CompletionsUsage.class));
	}
}
