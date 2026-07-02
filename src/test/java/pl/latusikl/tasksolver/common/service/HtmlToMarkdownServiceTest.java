package pl.latusikl.tasksolver.common.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HtmlToMarkdownServiceTest
{
	private HtmlToMarkdownService service;

	@BeforeEach
	void setUp()
	{
		service = new HtmlToMarkdownService();
	}

	@Test
	void shouldReturnMarkdown_whenGivenSimpleHeading()
	{
		//given
		final String html = "<h1>Title</h1>";

		//when
		final String markdown = service.convert(html);

		//then
		assertTrue(markdown.contains("Title"));
	}

	@Test
	void shouldReturnEmptyString_whenHtmlIsBlank()
	{
		//given
		final String html = "   ";

		//when
		final String markdown = service.convert(html);

		//then
		assertEquals("", markdown);
	}
}
