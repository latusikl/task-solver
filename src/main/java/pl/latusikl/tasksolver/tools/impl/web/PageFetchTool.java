package pl.latusikl.tasksolver.tools.impl.web;

import java.net.URI;

import org.hibernate.validator.constraints.URL;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.common.service.HtmlToMarkdownService;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@Slf4j
@FunctionTool(
		name = "page-fetch",
		summary = "Fetch webpage as Markdown",
		description = """
				Fetches the content of the page under the provided URL and return its content as a markdown file.
				Use this tool to retrieve information from web pages when you need to extract specific data.
				The page must be publicly available and not behind any authentication.
				""",
		paramsClass = PageFetchTool.Params.class)
public class PageFetchTool implements AnnotationDrivenTool<PageFetchTool.Params>
{
	private final RestClient restClient;
	private final HtmlToMarkdownService htmlToMarkdownService;

	public PageFetchTool(final RestClient.Builder restClientBuilder, final HtmlToMarkdownService htmlToMarkdownService)
	{
		this.restClient = restClientBuilder.build();
		this.htmlToMarkdownService = htmlToMarkdownService;
	}

	public static class Params
	{
		@NotBlank(message = "The 'url' parameter must be provided and must be valid URL.")
		@ToolParam(name = "url", description = "The URL to fetch the content from.")
		@URL(message = "Provided value for 'url' is not a valid URL.")
		public String url;

	}

	@Override
	public ToolCallResponse run(final PageFetchTool.Params params, final ToolCallContext ctx)
	{
		try
		{
			final URI uri = URI.create(params.url);

			final String rawContent = restClient.get()
			                                    .uri(uri)
			                                    .retrieve()
			                                    .toEntity(String.class)
			                                    .getBody();

			final String markdownContent = htmlToMarkdownService.convert(rawContent);
			return ToolCallResponse.proceed(ToolResponse.ok("Content fetched and converted to markdown.", markdownContent), ctx);
		}
		catch (final HttpStatusCodeException e)
		{
			log.warn("Failed to fetch content from URL: {}. Status code: {}, Response body: {}", params.url, e.getStatusCode(), e.getResponseBodyAsString());
			return ToolCallResponse.proceed(ToolResponse.err("Failed to fetch content from URL: " + e.getStatusCode() + " Error: " + e.getResponseBodyAsString()), ctx);
		}
		catch (final Exception e)
		{
			return ToolCallResponse.proceed(ToolResponse.err("Failed to fetch content from URL: " + e.getMessage()), ctx);
		}
	}
}
