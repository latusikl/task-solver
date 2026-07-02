package pl.latusikl.tasksolver.tools.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.firecrawl.client.FirecrawlClient;

@Configuration
public class ToolsConfig
{
	@Bean
	public FirecrawlClient firecrawlClient(@Value("${ai.firecrawl.api-key}") final String apiKey)
	{
		return FirecrawlClient.builder()
		                      .maxRetries(3)
		                      .timeoutMs(3000)
		                      .apiKey(apiKey)
		                      .build();
	}
}
