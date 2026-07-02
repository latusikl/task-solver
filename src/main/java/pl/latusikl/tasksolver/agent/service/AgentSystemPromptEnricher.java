package pl.latusikl.tasksolver.agent.service;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

/// Handles enriching all system prompts of defined agents with common required content
/// The content is defined in resources specified by `ai.agents.system-prompt-enrichers` property
/// Order of enrichers is defined by the order of resources in the property
@Slf4j
@Component
public class AgentSystemPromptEnricher
{
	private static final String ENRICHER_RESOURCE_PATH_PREFIX = "classpath:agents/system-prompt-enrichers";
	private final List<Resource> systemPromptEnrichers;
	private String combinedEnricherAppendix;
	private final ResourceLoader resourceLoader;

	public AgentSystemPromptEnricher(@Value("${ai.agents.system-prompt-enrichers}") final List<String> systemPromptEnrichersNames, final ResourceLoader resourceLoader)
	{
		this.resourceLoader = resourceLoader;
		this.systemPromptEnrichers = mapToResources(systemPromptEnrichersNames);
	}

	private List<Resource> mapToResources(final List<String> systemPromptEnrichers)
	{
		boolean hasInvalidResource = false;

		final List<Resource> systemPromptEnricherResources = new ArrayList<>();

		for (final String enricherFileName : systemPromptEnrichers)
		{
			final String enricherResourcePath = ENRICHER_RESOURCE_PATH_PREFIX + "/" + enricherFileName;
			final Resource resource = resourceLoader.getResource(enricherResourcePath);
			if (!resource.isReadable() || !resource.isFile())
			{
				log.error("System prompt enricher resource '{}' is not valid! Exist: {} IsFile: {}", enricherResourcePath, resource.exists(), resource.isFile());
				hasInvalidResource = true;
			}
			systemPromptEnricherResources.add(resource);
		}

		if (hasInvalidResource)
		{
			throw new IllegalArgumentException("Invalid resource definitions detected. Please see the logs.");
		}
		return systemPromptEnricherResources;
	}

	@PostConstruct
	private void combineEnrichers()
	{
		final StringBuilder sb = new StringBuilder();
		for (final Resource resource : systemPromptEnrichers)
		{
			try
			{
				final String enricherContent = resource.getContentAsString(Charset.defaultCharset());
				sb.append(enricherContent).append("\n");
				log.info("Loaded system prompt enricher resource '{}'", resource.getFilename());
			}
			catch (final IOException e)
			{
				log.warn("Failed to read system prompt enricher resource '{}'", resource.getFilename(), e);
			}
		}
		combinedEnricherAppendix = sb.toString();
	}

	public String enrich(final String systemPrompt)
	{
		return systemPrompt + "\n" + combinedEnricherAppendix;
	}
}
