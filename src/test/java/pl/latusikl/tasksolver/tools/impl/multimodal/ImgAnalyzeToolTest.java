package pl.latusikl.tasksolver.tools.impl.multimodal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import pl.latusikl.tasksolver.multimodal.ImageAnalysisService;
import pl.latusikl.tasksolver.multimodal.MultimodalServiceException;
import pl.latusikl.tasksolver.multimodal.dto.ImgAnalysisResultDto;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;

@ExtendWith(MockitoExtension.class)
class ImgAnalyzeToolTest
{
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	@Mock
	private ImageAnalysisService imageAnalysisService;

	private ImgAnalyzeTool tool;
	private ToolCallContext ctx;

	@BeforeAll
	static void initValidator()
	{
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterAll
	static void closeValidator()
	{
		if (validatorFactory != null)
		{
			validatorFactory.close();
		}
	}

	@BeforeEach
	void setUp()
	{
		tool = new ImgAnalyzeTool(imageAnalysisService);
		final UUID sessionId = UUID.randomUUID();
		ctx = new ToolCallContext(sessionId, UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(sessionId), "call-" + UUID.randomUUID());
	}

	@Test
	void shouldDelegateToServiceWithDefaultPromptWhenVisionPromptIsNull()
	{
		// given
		final ImgAnalyzeTool.Params params = new ImgAnalyzeTool.Params();
		params.imgUrl = "https://example.com/image.png";
		params.prompt = null;
		final ImgAnalysisResultDto dto = new ImgAnalysisResultDto("s", "d");
		when(imageAnalysisService.analyzeUrlImg(params.imgUrl, ctx.sessionId())).thenReturn(dto);

		// when
		tool.run(params, ctx);

		// then
		verify(imageAnalysisService).analyzeUrlImg(params.imgUrl, ctx.sessionId());
		verifyNoMoreInteractions(imageAnalysisService);
	}

	@Test
	void shouldDelegateToServiceWithCustomPromptWhenVisionPromptIsProvided()
	{
		// given
		final ImgAnalyzeTool.Params params = new ImgAnalyzeTool.Params();
		params.imgUrl = "https://example.com/image.png";
		params.prompt = "List all licence plates";
		final ImgAnalysisResultDto dto = new ImgAnalysisResultDto("s", "d");
		when(imageAnalysisService.analyzeUrlImg(params.imgUrl, ctx.sessionId(), params.prompt)).thenReturn(dto);

		// when
		tool.run(params, ctx);

		// then
		verify(imageAnalysisService).analyzeUrlImg(params.imgUrl, ctx.sessionId(), params.prompt);
		verify(imageAnalysisService, never()).analyzeUrlImg(params.imgUrl, ctx.sessionId());
	}

	@Test
	void shouldReturnSuccessfulToolCallResponseWithAnalysisResult()
	{
		// given
		final ImgAnalyzeTool.Params params = new ImgAnalyzeTool.Params();
		params.imgUrl = "https://example.com/image.png";
		final ImgAnalysisResultDto dto = new ImgAnalysisResultDto("a cat", "tabby cat on a chair");
		when(imageAnalysisService.analyzeUrlImg(params.imgUrl, ctx.sessionId())).thenReturn(dto);

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertThat(result.response().success()).isTrue();
		assertThat(result.response().data()).isEqualTo(dto);
		assertThat(result.callId()).isEqualTo(ctx.toolCallId());
		assertThat(result.isToolStop()).isFalse();
	}

	@Test
	void shouldPropagateImgAnalysisExceptionFromService()
	{
		// given
		final ImgAnalyzeTool.Params params = new ImgAnalyzeTool.Params();
		params.imgUrl = "https://example.com/image.png";
		final MultimodalServiceException expected = new MultimodalServiceException("upstream failure");
		when(imageAnalysisService.analyzeUrlImg(params.imgUrl, ctx.sessionId())).thenThrow(expected);

		// when / then
		assertThatThrownBy(() -> tool.run(params, ctx)).isSameAs(expected);
	}

	@Test
	void shouldFailValidationWhenImgUrlIsBlank()
	{
		// given
		final ImgAnalyzeTool.Params params = new ImgAnalyzeTool.Params();
		params.imgUrl = " ";
		params.prompt = "anything";

		// when
		final Set<ConstraintViolation<ImgAnalyzeTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).extracting(v -> v.getPropertyPath().toString()).containsExactly("imgUrl");
	}
}
