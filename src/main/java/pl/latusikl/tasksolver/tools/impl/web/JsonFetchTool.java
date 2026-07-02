package pl.latusikl.tasksolver.tools.impl.web;

import java.net.URI;

import org.hibernate.validator.constraints.URL;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import tools.jackson.databind.JsonNode;

@Slf4j
@FunctionTool(
		name = "json-fetch",
		summary = "Fetch JSON from URL",
		description = """
				Fetches the JSON content that is available under given URL.
				Use this tool to retrieve information from URLs that indicate that the content can be retrieved as JSON.
				The page must be publicly available and not behind any authentication.
				""",
		paramsClass = JsonFetchTool.Params.class)
public class JsonFetchTool implements AnnotationDrivenTool<JsonFetchTool.Params>
{
	private final RestClient restClient;

	public JsonFetchTool(final RestClient.Builder restClientBuilder)
	{
		this.restClient = restClientBuilder.build();
	}

	public static class Params
	{
		@NotBlank(message = "The 'url' parameter must be provided and must be valid URL.")
		@ToolParam(name = "url", description = "The URL to fetch the JSON content from.")
		@URL(message = "Provided value for 'url' is not a valid URL.")
		public String url;

	}

	@Override
	public ToolCallResponse run(final JsonFetchTool.Params params, final ToolCallContext ctx)
	{
		try
		{
			final URI uri = URI.create(params.url);

			final JsonNode jsonContent = restClient.get()
			                                       .uri(uri)
			                                       .accept(MediaType.APPLICATION_JSON)
			                                       .retrieve()
			                                       .toEntity(JsonNode.class)
			                                       .getBody();

			return ToolCallResponse.proceed(ToolResponse.ok("JSON Content retrieved!", jsonContent), ctx);
		}
		catch (final HttpStatusCodeException e)
		{
			log.warn("Failed to fetch content from URL: {}. Status code: {}, Response body: {}", params.url, e.getStatusCode(), e.getResponseBodyAsString());
			return ToolCallResponse.proceed(
					ToolResponse.err("Failed to fetch JSON content with status code: " + e.getStatusCode() + " Error: " + e.getResponseBodyAsString()),
					ctx);
		}
		catch (final Exception e)
		{
			return ToolCallResponse.proceed(ToolResponse.err("Unexpected error occurred when fetchin JSON content: " + e.getMessage()), ctx);
		}
	}
}
