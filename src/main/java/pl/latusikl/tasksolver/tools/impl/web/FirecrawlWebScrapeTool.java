package pl.latusikl.tasksolver.tools.impl.web;

import java.util.List;

import org.hibernate.validator.constraints.URL;

import com.firecrawl.client.FirecrawlClient;
import com.firecrawl.models.ScrapeOptions;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.tools.impl.dto.ScrapeFormat;

@Slf4j
@FunctionTool(
		name = "web-scrape-tool",
		summary = "Scrape a web page",
		description = """
				Allows to perform the web scraping of given URL to get detailed information about the page content.
				""",
		paramsClass = FirecrawlWebScrapeTool.Params.class)
@RequiredArgsConstructor
public class FirecrawlWebScrapeTool implements AnnotationDrivenTool<FirecrawlWebScrapeTool.Params>
{

	private final FirecrawlClient firecrawlClient;

	public static class Params
	{
		@NotBlank(message = "The 'url' parameter must be provided and must be valid URL.")
		@ToolParam(name = "url", description = "The URL of the page to scrape")
		@URL(message = "Provided value for 'url' is not a valid URL.")
		public String url;

		@NotNull
		@ToolParam(name = "format", description = "Format of the returned scraped value. Supported formats are: MARKDOWN, SUMMARY")
		public ScrapeFormat format;
	}

	@Override
	public ToolCallResponse run(final FirecrawlWebScrapeTool.Params params, final ToolCallContext ctx)
	{
		try
		{
			//https://docs.firecrawl.dev/features/scrape
			final var scrapeOptions = ScrapeOptions.builder()
			                                       .formats(List.of(params.format.getFormatValue()))
			                                       .blockAds(true)
			                                       .onlyMainContent(true)
			                                       .removeBase64Images(true)
			                                       .build();
			final var scrapeResult = firecrawlClient.scrape(params.url, scrapeOptions);

			return switch (params.format)
			{
				case SUMMARY -> ToolCallResponse.proceed(ToolResponse.ok("Summary of the web scrape created,", scrapeResult.getSummary()), ctx);
				case MARKDOWN -> ToolCallResponse.proceed(ToolResponse.ok("Markdown content of the web scrape created,", scrapeResult.getMarkdown()), ctx);
			};
		}
		catch (final Exception e)
		{
			return ToolCallResponse.proceed(ToolResponse.err("Unexpected error occurred running the web search: '" + e.getMessage() + "'"), ctx);
		}
	}
}
