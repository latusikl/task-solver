package pl.latusikl.tasksolver.common.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import pl.latusikl.tasksolver.common.exception.CsvParsingException;

class CsvParsingServiceTest
{
	private CsvParsingService csvParsingService;

	@BeforeEach
	void setUp()
	{
		csvParsingService = new CsvParsingService();
	}

	private Resource csvResource(final String content)
	{
		return new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void shouldReturnAllRowsWhenCsvIsValid()
	{
		// given
		final Resource resource = csvResource("col1,col2\nvalue1,value2\nvalue3,value4\n");

		// when
		final List<String> result = csvParsingService.parse(resource, row -> row.get("col1"));

		// then
		assertThat(result).containsExactly("value1", "value3");
	}

	@Test
	void shouldReturnEmptyListWhenCsvIsEmpty()
	{
		// given
		final Resource resource = csvResource("col1,col2\n");

		// when
		final List<String> result = csvParsingService.parse(resource, row -> row.get("col1"));

		// then
		assertThat(result).isEmpty();
	}

	@Test
	void shouldThrowCsvParsingExceptionWhenCsvIsMalformed()
	{
		// given — resource that throws on getInputStream
		final Resource badResource = new ByteArrayResource("ok".getBytes())
		{
			@Override
			public java.io.InputStream getInputStream()
			{
				throw new RuntimeException("simulated IO failure");
			}
		};

		// when / then
		assertThatThrownBy(() -> csvParsingService.parse(badResource, row -> row.get(0)))
				.isInstanceOf(CsvParsingException.class);
	}

	@Test
	void shouldApplyMapperFunctionToEachRecord()
	{
		// given
		final Resource resource = csvResource("name,value\nalpha,1\nbeta,2\ngamma,3\n");

		// when
		final List<String> names = csvParsingService.parse(resource, row -> row.get("name").toUpperCase());

		// then
		assertThat(names).containsExactly("ALPHA", "BETA", "GAMMA");
	}

	@Test
	void shouldSkipHeaderRowWhenConfigured()
	{
		// given
		final Resource resource = csvResource("header1,header2\ndata1,data2\n");

		// when
		final List<String> result = csvParsingService.parse(resource, row -> row.get("header1"));

		// then — only data row is mapped, header is not present as a record
		assertThat(result).hasSize(1);
		assertThat(result.getFirst()).isEqualTo("data1");
	}
}
