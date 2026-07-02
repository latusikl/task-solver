package pl.latusikl.tasksolver.tools.impl.dto;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

import lombok.Getter;

public enum ScrapeFormat
{
	MARKDOWN("markdown"), SUMMARY("summary");

	ScrapeFormat(final String format)
	{
		this.formatValue = format;
	}

	@Getter
	private final String formatValue;

	public static String valuesString()
	{
		return Arrays.stream(values())
		             .map(Objects::toString)
		             .collect(Collectors.joining(","));
	}
}
