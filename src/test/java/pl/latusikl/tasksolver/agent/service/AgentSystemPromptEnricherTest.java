package pl.latusikl.tasksolver.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@ExtendWith(MockitoExtension.class)
class AgentSystemPromptEnricherTest
{
	@Mock
	private ResourceLoader resourceLoader;

	@Test
	void shouldAppendSingleEnricherContentAfterNewline() throws Exception
	{
		// given
		final Resource mockResource = validResource("Tools are available.");
		when(resourceLoader.getResource(any(String.class))).thenReturn(mockResource);

		final AgentSystemPromptEnricher enricher = new AgentSystemPromptEnricher(List.of("tools.md"), resourceLoader);
		triggerPostConstruct(enricher);

		// when
		final String result = enricher.enrich("Be helpful.");

		// then
		assertThat(result).isEqualTo("Be helpful.\nTools are available.\n");
	}

	@Test
	void shouldAppendAllEnricherContentsInOrder() throws Exception
	{
		// given
		final Resource firstResource = validResource("First enricher.");
		final Resource secondResource = validResource("Second enricher.");
		when(resourceLoader.getResource("classpath:agents/system-prompt-enrichers/first.md")).thenReturn(firstResource);
		when(resourceLoader.getResource("classpath:agents/system-prompt-enrichers/second.md")).thenReturn(secondResource);

		final AgentSystemPromptEnricher enricher = new AgentSystemPromptEnricher(
				List.of("first.md", "second.md"), resourceLoader);
		triggerPostConstruct(enricher);

		// when
		final String result = enricher.enrich("Base prompt.");

		// then
		assertThat(result).isEqualTo("Base prompt.\nFirst enricher.\nSecond enricher.\n");
	}

	@Test
	void shouldReturnOriginalPromptWithNewlineWhenNoEnrichersConfigured() throws Exception
	{
		// given — empty enricher list → @PostConstruct produces empty appendix
		final AgentSystemPromptEnricher enricher = new AgentSystemPromptEnricher(List.of(), resourceLoader);
		triggerPostConstruct(enricher);

		// when
		final String result = enricher.enrich("My prompt.");

		// then
		assertThat(result).isEqualTo("My prompt.\n");
	}

	@Test
	void shouldThrowExceptionWhenEnricherResourceIsNotReadable()
	{
		// given
		final Resource invalidResource = mock(Resource.class);
		when(invalidResource.isReadable()).thenReturn(false);
		when(invalidResource.isFile()).thenReturn(true);
		when(invalidResource.exists()).thenReturn(false);
		when(resourceLoader.getResource(any(String.class))).thenReturn(invalidResource);

		// when / then
		assertThatThrownBy(() -> new AgentSystemPromptEnricher(List.of("missing.md"), resourceLoader))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void shouldHandleIOExceptionDuringCombineBySkippingEnricher() throws Exception
	{
		// given
		final Resource brokenResource = mock(Resource.class);
		when(brokenResource.isReadable()).thenReturn(true);
		when(brokenResource.isFile()).thenReturn(true);
		when(brokenResource.getContentAsString(any(Charset.class))).thenThrow(new IOException("disk error"));
		when(resourceLoader.getResource(any(String.class))).thenReturn(brokenResource);

		final AgentSystemPromptEnricher enricher = new AgentSystemPromptEnricher(List.of("broken.md"), resourceLoader);

		// when — @PostConstruct must not throw even when reading fails; enricher content is skipped
		triggerPostConstruct(enricher);
		final String result = enricher.enrich("Base.");

		// then
		assertThat(result).isEqualTo("Base.\n");
	}

	private Resource validResource(final String content) throws IOException
	{
		final Resource resource = mock(Resource.class);
		when(resource.isReadable()).thenReturn(true);
		when(resource.isFile()).thenReturn(true);
		when(resource.getContentAsString(any(Charset.class))).thenReturn(content);
		return resource;
	}

	private void triggerPostConstruct(final AgentSystemPromptEnricher enricher) throws Exception
	{
		final Method method = AgentSystemPromptEnricher.class.getDeclaredMethod("combineEnrichers");
		method.setAccessible(true);
		method.invoke(enricher);
	}
}
