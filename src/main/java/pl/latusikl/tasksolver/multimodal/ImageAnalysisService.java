package pl.latusikl.tasksolver.multimodal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.web.client.RestClientResponseException;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionResponse;
import pl.latusikl.tasksolver.aiclient.dto.completions.Choice;
import pl.latusikl.tasksolver.aiclient.dto.completions.TypedMsgContent;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.multimodal.dto.ImgAnalysisResultDto;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.TypedMsg;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
public class ImageAnalysisService
{
	private final String defaultPrompt;
	private final AiClient aiClient;
	private final String imageModel;
	private final JsonMapper jsonMapper;
	private final AuditLogger auditLogger;

	public ImageAnalysisService(@Value("classpath:prompts/img-vision-default-prompt.md") final Resource resource,
	                            @Value("${ai.image-model}") final String imageModel,
	                            final AiClient aiClient,
	                            final JsonMapper jsonMapper,
	                            final AuditLogger auditLogger) throws IOException
	{
		this.defaultPrompt = resource.getContentAsString(StandardCharsets.UTF_8);
		this.imageModel = imageModel;
		this.aiClient = aiClient;
		this.jsonMapper = jsonMapper;
		this.auditLogger = auditLogger;
	}

	public ImgAnalysisResultDto analyzeLocalImg(final String base64Img, final MimeType mimeType, final UUID sessionId)
	{
		final String imgUrl = "data:" + mimeType.toString() + ";base64," + base64Img;
		return analyzeImgInternal(imgUrl, sessionId, defaultPrompt);
	}

	public ImgAnalysisResultDto analyzeUrlImg(final String imgUrl, final UUID sessionId)
	{
		return analyzeImgInternal(imgUrl, sessionId, defaultPrompt);
	}

	public ImgAnalysisResultDto analyzeLocalImg(final String base64Img, final MimeType mimeType, final UUID sessionId, final String prompt)
	{
		final String imgUrl = "data:" + mimeType.toString() + ";base64," + base64Img;
		return analyzeImgInternal(imgUrl, sessionId, prompt);
	}

	public ImgAnalysisResultDto analyzeUrlImg(final String imgUrl, final UUID sessionId, final String prompt)
	{
		return analyzeImgInternal(imgUrl, sessionId, prompt);
	}

	private ImgAnalysisResultDto analyzeImgInternal(final String imgUrlOrDataUri, final UUID sessionId, final String prompt)
	{
		final List<BaseMsg> msgs = analyzeImagePromptMessages(imgUrlOrDataUri, prompt);
		final ChatCompletionRequest imgRequest = createImgRequest(msgs, sessionId);
		try
		{
			final ChatCompletionResponse response = aiClient.sendStructuredCompletion(imgRequest, sessionId, ImgAnalysisResultDto.class)
			                                                .getBody();
			final String json = extractStructuredJsonContent(response);
			final ImgAnalysisResultDto resultDto = jsonMapper.readValue(json, ImgAnalysisResultDto.class);
			auditLogger.imgAnalyzed(sessionId, resultDto);
			return resultDto;
		}
		catch (final RestClientResponseException e)
		{
			throw new MultimodalServiceException("Failed to analyze the provided image.", e);
		}
		catch (final JacksonException e)
		{
			throw new MultimodalServiceException("Failed to parse image analysis response.", e);
		}
	}

	private String extractStructuredJsonContent(final ChatCompletionResponse response)
	{
		if (response == null || response.choices() == null || response.choices().isEmpty())
		{
			throw new MultimodalServiceException("Image analysis response contained no choices.");
		}
		final Choice choice = response.choices().getFirst();
		if (choice.message() == null || choice.message().getContentForUsr() == null)
		{
			throw new MultimodalServiceException("Image analysis response contained no message content.");
		}
		return choice.message().getContentForUsr();
	}

	private ChatCompletionRequest createImgRequest(final List<BaseMsg> msgs, final UUID sessionId)
	{
		return ChatCompletionRequest.builder()
		                            .sessionId(sessionId)
		                            .model(imageModel)
		                            .messages(msgs)
		                            .build();
	}

	private List<BaseMsg> analyzeImagePromptMessages(final String urlOrContent, final String prompt)
	{
		final TypedMsgContent promptMsg = buildPromptMsg(prompt);

		final var typedMsgContentImage = TypedMsgContent.builder()
		                                                .type(TypedMsgContent.MsgType.IMAGE_URL)
		                                                .imageUrl(
				                                                TypedMsgContent.ImageUrl.builder()
				                                                                        .url(urlOrContent)
				                                                                        .build())
		                                                .build();

		final BaseMsg msg = TypedMsg.builder()
		                            .role(BaseMsg.Role.USER)
		                            .content(List.of(promptMsg, typedMsgContentImage))
		                            .build();
		return List.of(msg);
	}

	private TypedMsgContent buildPromptMsg(final String prompt)
	{
		return TypedMsgContent.builder()
		                      .type(TypedMsgContent.MsgType.TEXT)
		                      .text(prompt)
		                      .build();
	}
}
