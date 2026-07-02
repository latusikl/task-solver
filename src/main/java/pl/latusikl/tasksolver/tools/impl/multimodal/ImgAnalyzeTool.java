package pl.latusikl.tasksolver.tools.impl.multimodal;

import static pl.latusikl.tasksolver.tools.api.model.ToolResponse.ok;

import org.hibernate.validator.constraints.URL;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.multimodal.ImageAnalysisService;
import pl.latusikl.tasksolver.multimodal.dto.ImgAnalysisResultDto;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;

@FunctionTool(
		name = "image-analyze",
		summary = "Analyze the immage",
		description = "Carry-out image analysis and return the textual description of the image content or response to the question related to the image.",
		paramsClass = ImgAnalyzeTool.Params.class
)
@RequiredArgsConstructor
public class ImgAnalyzeTool implements AnnotationDrivenTool<ImgAnalyzeTool.Params>
{
	private final ImageAnalysisService imageAnalysisService;

	public static class Params
	{
		@URL
		@ToolParam(name = "imgUrl", description = "URL of the image to analyze")
		public String imgUrl;

		@ToolParam(name = "prompt", description = "Prompt describing what kind of analysis or information is expected to get from the image. If not provided default generic one is used.", required = false)
		public String prompt;
	}

	@Override
	public ToolCallResponse run(final Params params, final ToolCallContext ctx)
	{
		final ImgAnalysisResultDto analysisResultDto;
		if (params.prompt != null)
		{
			analysisResultDto = imageAnalysisService.analyzeUrlImg(params.imgUrl, ctx.sessionId(), params.prompt);
		}
		else
		{
			analysisResultDto = imageAnalysisService.analyzeUrlImg(params.imgUrl, ctx.sessionId());
		}

		return ToolCallResponse.proceed(ok("Image analysis performed.", analysisResultDto), ctx);
	}
}
