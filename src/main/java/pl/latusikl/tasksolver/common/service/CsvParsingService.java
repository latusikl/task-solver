package pl.latusikl.tasksolver.common.service;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.common.exception.CsvParsingException;

@Slf4j
@Service
public class CsvParsingService
{
	private static final CSVFormat CSV_FORMAT = CSVFormat.DEFAULT.builder()
	                                                             .setHeader()
	                                                             .setSkipHeaderRecord(true)
	                                                             .setTrim(true)
	                                                             .get();

	public <T> List<T> parse(final Resource resource, final Function<CSVRecord, T> rowMapper)
	{
		try (final var reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8);
		     final var parser = CSV_FORMAT.parse(reader))
		{
			final List<T> result = parser.stream()
			                             .map(rowMapper)
			                             .toList();
			log.info("Parsed {} records from {}", result.size(), resource.getFilename());
			return result;
		}
		catch (final Exception e)
		{
			throw new CsvParsingException("Failed to parse CSV resource: " + resource.getFilename(), e);
		}
	}
}
