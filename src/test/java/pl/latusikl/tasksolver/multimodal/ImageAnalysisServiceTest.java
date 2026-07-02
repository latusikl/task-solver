package pl.latusikl.tasksolver.multimodal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpServerErrorException;

import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionResponse;
import pl.latusikl.tasksolver.aiclient.dto.completions.Choice;
import pl.latusikl.tasksolver.aiclient.dto.completions.TypedMsgContent;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.multimodal.dto.ImgAnalysisResultDto;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import pl.latusikl.tasksolver.workflow.msg.TypedMsg;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ImageAnalysisServiceTest
{
	private static final String DEFAULT_PROMPT = "Default vision prompt";
	private static final String IMAGE_MODEL = "test-image-model";
	private static final String IMG_URL = "https://example.com/image.png";
	private static final String STRUCTURED_JSON = "{\"summary\":\"a cat\",\"description\":\"a tabby cat sitting on a chair\"}";

	@Mock
	private AiClient aiClient;

	@Mock
	private JsonMapper jsonMapper;

	@Mock
	private AuditLogger auditLogger;

	private ImageAnalysisService service;

	@BeforeEach
	void setUp() throws Exception
	{
		service = new ImageAnalysisService(
				new ByteArrayResource(DEFAULT_PROMPT.getBytes()),
				IMAGE_MODEL,
				aiClient,
				jsonMapper,
				auditLogger);
	}

	@Test
	void shouldReturnAnalysisResultWhenAiClientReturnsValidStructuredResponse() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final ImgAnalysisResultDto expected = new ImgAnalysisResultDto("a cat", "a tabby cat sitting on a chair");
		stubAiResponseWithJson(STRUCTURED_JSON);
		when(jsonMapper.readValue(STRUCTURED_JSON, ImgAnalysisResultDto.class)).thenReturn(expected);

		// when
		final ImgAnalysisResultDto result = service.analyzeUrlImg(IMG_URL, sessionId);

		// then
		assertThat(result).isEqualTo(expected);
	}

	@Test
	void shouldUseDefaultPromptWhenCalledWithoutPromptArgument() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithJson(STRUCTURED_JSON);
		when(jsonMapper.readValue(STRUCTURED_JSON, ImgAnalysisResultDto.class))
				.thenReturn(new ImgAnalysisResultDto("s", "d"));

		// when
		service.analyzeUrlImg(IMG_URL, sessionId);

		// then
		final ChatCompletionRequest captured = captureRequest();
		assertThat(extractPromptText(captured)).isEqualTo(DEFAULT_PROMPT);
	}

	@Test
	void shouldUseCustomPromptWhenProvided() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final String customPrompt = "Find all licence plates in the image.";
		stubAiResponseWithJson(STRUCTURED_JSON);
		when(jsonMapper.readValue(STRUCTURED_JSON, ImgAnalysisResultDto.class))
				.thenReturn(new ImgAnalysisResultDto("s", "d"));

		// when
		service.analyzeUrlImg(IMG_URL, sessionId, customPrompt);

		// then
		final ChatCompletionRequest captured = captureRequest();
		assertThat(extractPromptText(captured)).isEqualTo(customPrompt);
	}

	@Test
	void shouldUseConfiguredImageModelInRequest() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithJson(STRUCTURED_JSON);
		when(jsonMapper.readValue(STRUCTURED_JSON, ImgAnalysisResultDto.class))
				.thenReturn(new ImgAnalysisResultDto("s", "d"));

		// when
		service.analyzeUrlImg(IMG_URL, sessionId);

		// then
		final ChatCompletionRequest captured = captureRequest();
		assertThat(captured.model()).isEqualTo(IMAGE_MODEL);
	}

	@Test
	void shouldBuildRequestWithTextAndImageContentBlocks() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithJson(STRUCTURED_JSON);
		when(jsonMapper.readValue(STRUCTURED_JSON, ImgAnalysisResultDto.class))
				.thenReturn(new ImgAnalysisResultDto("s", "d"));

		// when
		service.analyzeUrlImg(IMG_URL, sessionId);

		// then
		final ChatCompletionRequest captured = captureRequest();
		assertThat(captured.messages()).hasSize(1);
		final BaseMsg msg = captured.messages().getFirst();
		assertThat(msg).isInstanceOf(TypedMsg.class);
		assertThat(msg.getRole()).isEqualTo(BaseMsg.Role.USER);

		final List<TypedMsgContent> content = ((TypedMsg) msg).getContent();
		assertThat(content).hasSize(2);
		assertThat(content.get(0).type()).isEqualTo(TypedMsgContent.MsgType.TEXT);
		assertThat(content.get(0).text()).isEqualTo(DEFAULT_PROMPT);
		assertThat(content.get(1).type()).isEqualTo(TypedMsgContent.MsgType.IMAGE_URL);
		assertThat(content.get(1).imageUrl().url()).isEqualTo(IMG_URL);
	}

	@Test
	void shouldThrowImgAnalysisExceptionWhenAiClientReturnsNullBody()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(aiClient.sendStructuredCompletion(any(), eq(sessionId), eq(ImgAnalysisResultDto.class)))
				.thenReturn(ResponseEntity.ok(null));

		// when / then
		assertThatThrownBy(() -> service.analyzeUrlImg(IMG_URL, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("no choices");
	}

	@Test
	void shouldThrowImgAnalysisExceptionWhenChoicesAreEmpty()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final ChatCompletionResponse response = new ChatCompletionResponse(
				"id", "chat.completion", 0L, IMAGE_MODEL, List.of(), null);
		when(aiClient.sendStructuredCompletion(any(), eq(sessionId), eq(ImgAnalysisResultDto.class)))
				.thenReturn(ResponseEntity.ok(response));

		// when / then
		assertThatThrownBy(() -> service.analyzeUrlImg(IMG_URL, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("no choices");
	}

	@Test
	void shouldThrowImgAnalysisExceptionWithCauseWhenAiClientThrowsRestClientResponseException()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final HttpServerErrorException underlying = HttpServerErrorException.create(
				HttpStatus.INTERNAL_SERVER_ERROR, "Boom", null, null, null);
		when(aiClient.sendStructuredCompletion(any(), eq(sessionId), eq(ImgAnalysisResultDto.class)))
				.thenThrow(underlying);

		// when / then
		assertThatThrownBy(() -> service.analyzeUrlImg(IMG_URL, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("Failed to analyze")
				.hasCause(underlying);
	}

	@Test
	void shouldThrowImgAnalysisExceptionWithCauseWhenJsonMapperFailsToParseResponse() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		stubAiResponseWithJson("not-json");
		final JacksonException parseError = mock(JacksonException.class);
		when(jsonMapper.readValue("not-json", ImgAnalysisResultDto.class)).thenThrow(parseError);

		// when / then
		assertThatThrownBy(() -> service.analyzeUrlImg(IMG_URL, sessionId))
				.isInstanceOf(MultimodalServiceException.class)
				.hasMessageContaining("parse")
				.hasCause(parseError);
	}

	private void stubAiResponseWithJson(final String jsonContent)
	{
		final StandardMsg msg = StandardMsg.builder()
		                                   .role(BaseMsg.Role.ASSISTANT)
		                                   .content(jsonContent)
		                                   .build();
		final ChatCompletionResponse response = new ChatCompletionResponse(
				"id", "chat.completion", 0L, IMAGE_MODEL,
				List.of(new Choice(0, msg, "stop")), null);
		when(aiClient.sendStructuredCompletion(any(), any(), eq(ImgAnalysisResultDto.class)))
				.thenReturn(ResponseEntity.ok(response));
	}

	private ChatCompletionRequest captureRequest()
	{
		final ArgumentCaptor<ChatCompletionRequest> captor = ArgumentCaptor.forClass(ChatCompletionRequest.class);
		verify(aiClient).sendStructuredCompletion(captor.capture(), any(), eq(ImgAnalysisResultDto.class));
		return captor.getValue();
	}

	private String extractPromptText(final ChatCompletionRequest request)
	{
		final TypedMsg msg = (TypedMsg) request.messages().getFirst();
		return msg.getContent().getFirst().text();
	}
}
