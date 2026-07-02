package pl.latusikl.tasksolver.aiclient;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionResponse;
import pl.latusikl.tasksolver.aiclient.dto.completions.JsonSchemaWrapper;
import pl.latusikl.tasksolver.aiclient.dto.completions.ResponseFormat;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionRequest;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionResponse;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionUsage;
import pl.latusikl.tasksolver.aiclient.dto.tts.SpeechRequest;
import pl.latusikl.tasksolver.common.service.JsonSchemaGenerator;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;
import tools.jackson.databind.JsonNode;

@Component
@Slf4j
public class AiClient
{
	private static final String COMPLETIONS_PATH = "/chat/completions";
	private static final String TRANSCRIPTIONS_PATH = "/audio/transcriptions";
	private static final String SPEECH_PATH = "/audio/speech";
	private static final String JSON_SCHEMA_TYPE = "json_schema";

	private final RestClient restClient;
	private final SessionStatsService sessionStatsService;
	private final JsonSchemaGenerator jsonSchemaService;
	private final RetryPolicy retryPolicy;

	@Autowired
	public AiClient(final RestClient.Builder builder,
	                @Value("${openrouter.api-url}") final String apiUrl,
	                @Value("${openrouter.api-key}") final String apiKey,
	                final SessionStatsService sessionStatsService,
	                final JsonSchemaGenerator jsonSchemaService)
	{
		this.restClient = builder.baseUrl(apiUrl)
		                         .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
		                         .build();
		this.sessionStatsService = sessionStatsService;
		this.jsonSchemaService = jsonSchemaService;
		this.retryPolicy = configureRetryPolicy();
	}

	AiClient(final RestClient.Builder builder,
	         final String apiUrl,
	         final String apiKey,
	         final SessionStatsService sessionStatsService,
	         final JsonSchemaGenerator jsonSchemaService,
	         final RetryPolicy retryPolicy)
	{
		this.restClient = builder.baseUrl(apiUrl)
		                         .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
		                         .build();
		this.sessionStatsService = sessionStatsService;
		this.jsonSchemaService = jsonSchemaService;
		this.retryPolicy = retryPolicy;
	}

	private RetryPolicy configureRetryPolicy()
	{
		final ExponentialBackOff backOff = new ExponentialBackOff();
		backOff.setInitialInterval(2000);
		backOff.setMaxAttempts(8);

		return RetryPolicy.builder()
		                  .backOff(backOff)
		                  .includes(HttpServerErrorException.class, HttpClientErrorException.TooManyRequests.class)
		                  .build();
	}

	public <T> ResponseEntity<ChatCompletionResponse> sendStructuredCompletion(final ChatCompletionRequest chatCompletionRequest,
	                                                                           final UUID sessionId,
	                                                                           final Class<T> responseClass)
	{
		final JsonNode schema = jsonSchemaService.generateSchema(responseClass);
		final ResponseFormat responseFormat = ResponseFormat.builder()
		                                                    .type(JSON_SCHEMA_TYPE)
		                                                    .jsonSchema(JsonSchemaWrapper.builder()
		                                                                                 .name(responseClass.getSimpleName())
		                                                                                 .strict(true)
		                                                                                 .schema(schema)
		                                                                                 .build())
		                                                    .build();

		final ChatCompletionRequest structuredRequest = ChatCompletionRequest.builder()
		                                                                     .model(chatCompletionRequest.model())
		                                                                     .sessionId(sessionId)
		                                                                     .messages(chatCompletionRequest.messages())
		                                                                     .tools(chatCompletionRequest.tools())
		                                                                     .temperature(chatCompletionRequest.temperature())
		                                                                     .maxTokens(chatCompletionRequest.maxTokens())
		                                                                     .responseFormat(responseFormat)
		                                                                     .build();

		return sendCompletion(structuredRequest, sessionId);
	}

	public ResponseEntity<ChatCompletionResponse> sendCompletion(final ChatCompletionRequest chatCompletionRequest, final UUID sessionId)
	{
		final var retryTemplate = new RetryTemplate(retryPolicy);

		final ResponseEntity<ChatCompletionResponse> response = retryTemplate.invoke(() -> restClient.post()
		                                                                                             .uri(COMPLETIONS_PATH)
		                                                                                             .contentType(MediaType.APPLICATION_JSON)
		                                                                                             .body(chatCompletionRequest)
		                                                                                             .retrieve()
		                                                                                             .toEntity(ChatCompletionResponse.class));

		if (response.getBody() != null && sessionId != null)
		{
			sessionStatsService.recordApiUsage(sessionId, response.getBody().usage());
		}

		return response;
	}

	public ResponseEntity<TranscriptionResponse> sendTranscription(final TranscriptionRequest request,
	                                                               final UUID sessionId)
	{
		final var retryTemplate = new RetryTemplate(retryPolicy);

		final ResponseEntity<TranscriptionResponse> response = retryTemplate.invoke(() -> restClient.post()
		                                                                                            .uri(TRANSCRIPTIONS_PATH)
		                                                                                            .contentType(MediaType.APPLICATION_JSON)
		                                                                                            .body(request)
		                                                                                            .retrieve()
		                                                                                            .toEntity(TranscriptionResponse.class));

		if (response.getBody() != null && sessionId != null)
		{
			final TranscriptionUsage transcriptionUsage = response.getBody().usage();
			if (transcriptionUsage != null)
			{
				sessionStatsService.recordApiUsage(sessionId, transcriptionUsage);
			}
		}

		return response;
	}

	public ResponseEntity<byte[]> sendSpeech(final SpeechRequest request, final UUID sessionId)
	{
		final var retryTemplate = new RetryTemplate(retryPolicy);

		sessionStatsService.recordApiCall(sessionId);
		return retryTemplate.invoke(() -> restClient.post()
		                                            .uri(SPEECH_PATH)
		                                            .contentType(MediaType.APPLICATION_JSON)
		                                            .body(request)
		                                            .retrieve()
		                                            .toEntity(byte[].class));
	}

}
