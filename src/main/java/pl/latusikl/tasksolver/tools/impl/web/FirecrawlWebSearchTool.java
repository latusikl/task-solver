package pl.latusikl.tasksolver.tools.impl.web;

import java.util.List;

import com.firecrawl.client.FirecrawlClient;
import com.firecrawl.models.SearchOptions;

import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@Slf4j
@FunctionTool(
		name = "web-search-tool",
		summary = "Search web",
		description = """
				Perform the web search for the given query.
				Returns the list of the search results from the web.
				Each result contains the following data:
				- URL
				- Title
				- Description
				- Category
				Example content of response data:
				```json
				[
				 {
				       "url": "https://github.com/example/neural-network",
				       "title": "Neural Network Implementation",
				       "description": "A PyTorch implementation of neural networks",
				       "category": "github"
				     },
				     {
				       "url": "https://arxiv.org/abs/2024.12345",
				       "title": "Advances in Neural Network Architecture",
				       "description": "Research paper on neural network improvements",
				       "category": "research"
				     }
				]
				```
				To get more details on given result use the `web-scrape-tool`
				""",
		paramsClass = FirecrawlWebSearchTool.Params.class)
@RequiredArgsConstructor
public class FirecrawlWebSearchTool implements AnnotationDrivenTool<FirecrawlWebSearchTool.Params>
{

	private final FirecrawlClient firecrawlClient;

	public static class Params
	{
		@NotBlank(message = "The 'query' parameter must be provided and must contain the search query.")
		@ToolParam(name = "query", description = "The search query to run.")
		public String query;

	}

	@Override
	public ToolCallResponse run(final FirecrawlWebSearchTool.Params params, final ToolCallContext ctx)
	{
		try
		{
			//See https://docs.firecrawl.dev/features/search
			final var searchOptions = SearchOptions.builder()
			                                       .ignoreInvalidURLs(true)
			                                       .limit(3)
			                                       .sources(List.of("web"))
			                                       .build();

			final var webSearchResult = firecrawlClient.search(params.query, searchOptions).getWeb();
			return ToolCallResponse.proceed(ToolResponse.ok("Web search completed successfully", webSearchResult), ctx);
		}
		catch (final Exception e)
		{
			return ToolCallResponse.proceed(ToolResponse.err("Unexpected error occurred running the web search: '" + e.getMessage() + "'"), ctx);
		}
	}
}
