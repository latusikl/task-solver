package pl.latusikl.tasksolver.common.service;

import org.springframework.stereotype.Service;

import com.vladsch.flexmark.html2md.converter.FlexmarkHtmlConverter;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.common.exception.HtmlToMarkdownException;

@Slf4j
@Service
public class HtmlToMarkdownService
{
	private final FlexmarkHtmlConverter converter;

	public HtmlToMarkdownService()
	{
		this.converter = FlexmarkHtmlConverter.builder().build();
	}

	public String convert(final String html)
	{
		if (html == null || html.isBlank())
		{
			return "";
		}
		try
		{
			return converter.convert(html);
		}
		catch (final Exception e)
		{
			throw new HtmlToMarkdownException("Failed to convert HTML to markdown", e);
		}
	}
}
