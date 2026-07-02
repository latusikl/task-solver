package pl.latusikl.tasksolver.aiclient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.retry.RetryPolicy;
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
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AiClientStructuredCompletionTest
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

		final var usage = new CompletionsUsage(10, 20, 30);
		final var response = new ChatCompletionResponse("id", "chat.completion", 0L, "model", List.of(), usage);
		when(responseSpec.toEntity(ChatCompletionResponse.class)).thenReturn(ResponseEntity.ok(response));

		final RetryPolicy fastPolicy = RetryPolicy.builder()
		                                          .backOff(new FixedBackOff(0, 2))
		                                          .includes(HttpServerErrorException.class,
				                                          HttpClientErrorException.TooManyRequests.class)
		                                          .build();

		aiClient = new AiClient(restClientBuilder, "https://api.example.com", "test-key",
				tokenStatisticsService, jsonSchemaService, fastPolicy);
	}

	@Test
	void shouldCallGenerateSchemaWithCorrectClass()
	{
		final ObjectNode schemaNode = new ObjectMapper().createObjectNode();
		when(jsonSchemaService.generateSchema(any())).thenReturn(schemaNode);

		final ChatCompletionRequest request = buildRequest();
		aiClient.sendStructuredCompletion(request, UUID.randomUUID(), SimpleOutput.class);

		verify(jsonSchemaService).generateSchema(SimpleOutput.class);
	}

	@Test
	void shouldSetResponseFormatWithJsonSchemaType()
	{
		final ObjectNode schemaNode = new ObjectMapper().createObjectNode();
		when(jsonSchemaService.generateSchema(any())).thenReturn(schemaNode);

		final ChatCompletionRequest request = buildRequest();
		aiClient.sendStructuredCompletion(request, UUID.randomUUID(), SimpleOutput.class);

		final ArgumentCaptor<ChatCompletionRequest> captor = ArgumentCaptor.forClass(ChatCompletionRequest.class);
		verify(requestBodySpec).body(captor.capture());

		final ChatCompletionRequest sent = captor.getValue();
		assertThat(sent.responseFormat()).isNotNull();
		assertThat(sent.responseFormat().type()).isEqualTo("json_schema");
		assertThat(sent.responseFormat().jsonSchema()).isNotNull();
		assertThat(sent.responseFormat().jsonSchema().name()).isEqualTo("SimpleOutput");
		assertThat(sent.responseFormat().jsonSchema().strict()).isTrue();
		assertThat(sent.responseFormat().jsonSchema().schema()).isSameAs(schemaNode);
	}

	@Test
	void shouldPreserveOriginalRequestFields()
	{
		final ObjectNode schemaNode = new ObjectMapper().createObjectNode();
		when(jsonSchemaService.generateSchema(any())).thenReturn(schemaNode);

		final List<BaseMsg> messages = List.of(
				StandardMsg.builder().role(BaseMsg.Role.USER).content("hello").build()
		);
		final ChatCompletionRequest request = ChatCompletionRequest.builder()
		                                                           .model("custom-model")
		                                                           .messages(messages)
		                                                           .temperature(0.5)
		                                                           .build();

		aiClient.sendStructuredCompletion(request, UUID.randomUUID(), SimpleOutput.class);

		final ArgumentCaptor<ChatCompletionRequest> captor = ArgumentCaptor.forClass(ChatCompletionRequest.class);
		verify(requestBodySpec).body(captor.capture());

		final ChatCompletionRequest sent = captor.getValue();
		assertThat(sent.model()).isEqualTo("custom-model");
		assertThat(sent.messages()).isSameAs(messages);
		assertThat(sent.temperature()).isEqualTo(0.5);
	}

	private ChatCompletionRequest buildRequest()
	{
		return ChatCompletionRequest.builder()
		                            .model("test-model")
		                            .messages(List.of(
				                            StandardMsg.builder()
				                                       .role(BaseMsg.Role.USER)
				                                       .content("test")
				                                       .build()
		                            ))
		                            .build();
	}

	record SimpleOutput(String result)
	{
	}
}
