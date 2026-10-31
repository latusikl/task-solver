# Task Solver

This is a pet project serving as an AI Agent Framework oriented on solving tasks and capturing flags confirming task resolution.

## Tech stack
- Spring Boot (no Spring AI to get more hands-on experience on playing around with AI integrations)
- PostgreSQL
- Static HTML UI (AI-generated one)
- OpenRouter for AI integration

## Core Concepts

1. Agents <br>
Reusable definitions that can be defined as part of the application code (`src/main/resources/agents/*.json`) or using the API.
Each agent consists of:
- System prompt
- List of the allowed tools
- Operation limit
- Name/Description

2. Session <br>
A logical workflow grouping consists of a set of agent instances, SSE streams, messages, etc.

3. Agent Instances <br>
Executions of agents within a session. With a lifecycle state. Each session has exactly one orchestrator instance and multiple subagents that can be started by the orchestrator.
Orchestrator runs asynchronously by default (outside the request thread).

4. Tools <br>
Reusable capabilities of the agent that can be called by the agent as part of the agentic loop.
Available tools include:
- Subagent Delegation
- WebSearch using Firecrawl
- JavaScript (ECMAScript) code execution using GraalVM Polyglot
- Image analysis
- User interaction (asking a question of the user)
- Plan tool (store and follow the plan of action)

5. Workflow <br>
This is the entry point for the task resolution. To start the workflow, you provide a task description.
As a result of the request, a new session is created with the orchestrator agent that plans and executes actions to solve the given task.

6. SSE <br>
Clients subscribe to a workflow/session SSE stream and receive real-time events (messages, tool calls, results, errors) while the agent runs.

7. Session Restoration <br>
The framework supports restoring/restarting an existing session. 
This allows us to keep the current session state and context, while also pausing the session, e.g., when additional information is required from the user.

8. Logging <br>
Agents' interactions (messages, tool calls, results) are logged when operating locally in a user-friendly format. 
(Possible to extend with auditing log format/consumer for other use cases)

9. Statistics <br>
Token usage (in/out) operations are counted per session and emitted as SSE events to clients for real-time monitoring.

10. Shared prompt enrichers <br>
For shared system prompts parts (e.g. description of tool formats, common guidelines, etc.), the application provides system prompt enriching functionality that adds predefined parts to all agents' system prompts.

## How to run it?

> [!NOTE]
> Project requires Java 25 and `docker-compose` to run locally

- Clone the repository
- Start PostgreSQL using `docker-compose up -d`
- Run `./gradlew bootRun`

## Technical Details

### Tool Definitions
The application provides a custom, annotation-driven way to define the tools that can be registered with agents.
Tools are created as part of the bean post-processing using the dynamic proxy to offload cross cuting concers such as:
- Parameter Validation (Hibernate Validator)
- Tool definition creation for the OpenRouter API
- Error handling
- Tools are registered Spring Beans to allow dependency injection

For more details, please check the [pl.latusikl.tasksolver.tools.api](src/main/java/pl/latusikl/tasksolver/tools/api) package.

#### Sample tool definition

```java
@FunctionTool(
		name = "web-scrape-tool",
		summary = "Scrape a web page",
		description = """
				Allows web scraping of a given URL to retrieve detailed information about the page's content.
				""",
		paramsClass = FirecrawlWebScrapeTool.Params.class)
@RequiredArgsConstructor
public class FirecrawlWebScrapeTool implements AnnotationDrivenTool<FirecrawlWebScrapeTool.Params>
{

	private final FirecrawlClient firecrawlClient;

	public static class Params
	{
		@NotBlank(message = "The 'url' parameter must be provided and must be a valid URL.")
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
    return ToolCallResponse.proceed(ToolResponse.ok("Summary of the web scrape created,", scrapeResults), ctx);
  }
```

### Agentic Loop

Please check the [pl.latusikl.tasksolver.agent.service.instance](src/main/java/pl/latusikl/tasksolver/agent/service/instance) package.

### Missing features
It is a pet project, so there will always be some, including but not limited to:
- User consent for tool usage
- Conversation compacting (e.g. observational memory or simply summarising to reduce context window size)
- Embeddings, e.g. using pgvector
- Sandboxed filesystem/bash
- MCP servers integration (e.g. using MCP protocol Java SDK)

