package pl.latusikl.tasksolver.tools.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import pl.latusikl.tasksolver.common.exception.HtmlToMarkdownException;
import pl.latusikl.tasksolver.common.service.HtmlToMarkdownService;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.impl.web.PageFetchTool;

@ExtendWith(MockitoExtension.class)
class UrlFetchToolTest
{
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	@Mock
	private RestClient.Builder restClientBuilder;

	@Mock
	private RestClient restClient;

	@Mock
	private RestClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;

	@Mock
	private RestClient.RequestHeadersSpec<?> requestHeadersSpec;

	@Mock
	private RestClient.ResponseSpec responseSpec;

	@Mock
	private HtmlToMarkdownService htmlToMarkdownService;

	private PageFetchTool tool;
	private ToolCallContext ctx;

	@BeforeAll
	static void initValidator()
	{
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterAll
	static void closeValidator()
	{
		if (validatorFactory != null)
		{
			validatorFactory.close();
		}
	}

	@BeforeEach
	void setUp()
	{
		when(restClientBuilder.build()).thenReturn(restClient);
		tool = new PageFetchTool(restClientBuilder, htmlToMarkdownService);

		final UUID sessionId = UUID.randomUUID();
		ctx = new ToolCallContext(sessionId, UUID.randomUUID(), UUID.randomUUID(),
				new LogEmitterContext(sessionId), "call-" + UUID.randomUUID());
	}

	@Test
	void shouldReturnMarkdownContent_whenResponseIs2xx()
	{
		// given
		final PageFetchTool.Params params = new PageFetchTool.Params();
		params.url = "https://example.com/page";
		doReturn(requestHeadersUriSpec).when(restClient).get();
		doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(any(URI.class));
		when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
		when(responseSpec.toEntity(String.class)).thenReturn(ResponseEntity.ok("<p>page content</p>"));
		when(htmlToMarkdownService.convert("<p>page content</p>")).thenReturn("page content");

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertThat(result.response().success()).isTrue();
		assertThat(result.response().data()).isEqualTo("page content");
		assertThat(result.isToolStop()).isFalse();
	}

	@Test
	void shouldReturnError_whenResponseIsNon2xx()
	{
		// given
		final PageFetchTool.Params params = new PageFetchTool.Params();
		params.url = "https://example.com/missing";
		doReturn(requestHeadersUriSpec).when(restClient).get();
		doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(any(URI.class));
		when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
		when(responseSpec.toEntity(String.class))
				.thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", new HttpHeaders(), new byte[0], null));

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).contains("404");
	}

	@Test
	void shouldReturnError_whenMarkdownConversionFails()
	{
		// given
		final PageFetchTool.Params params = new PageFetchTool.Params();
		params.url = "https://example.com/page";
		doReturn(requestHeadersUriSpec).when(restClient).get();
		doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(any(URI.class));
		when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
		when(responseSpec.toEntity(String.class)).thenReturn(ResponseEntity.ok("<bad html>"));
		when(htmlToMarkdownService.convert(anyString())).thenThrow(new HtmlToMarkdownException("conversion failed", new RuntimeException()));

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).isNotNull();
	}

	@Test
	void shouldReturnError_whenUrlIsMalformed()
	{
		// given
		final PageFetchTool.Params params = new PageFetchTool.Params();
		params.url = "not a valid url";

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).isNotNull();
	}

	@Test
	void shouldReturnError_whenNetworkErrorOccurs()
	{
		// given
		final PageFetchTool.Params params = new PageFetchTool.Params();
		params.url = "https://example.com/page";
		doReturn(requestHeadersUriSpec).when(restClient).get();
		doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(any(URI.class));
		doThrow(new RestClientException("Connection refused")).when(requestHeadersSpec).retrieve();

		// when
		final ToolCallResponse result = tool.run(params, ctx);

		// then
		assertThat(result.response().success()).isFalse();
		assertThat(result.response().error()).isNotNull();
	}

	@Test
	void shouldFailValidationWhenUrlIsNull()
	{
		// given
		final PageFetchTool.Params params = new PageFetchTool.Params();
		params.url = null;

		// when
		final Set<ConstraintViolation<PageFetchTool.Params>> violations = validator.validate(params);

		// then
		assertThat(violations).isNotEmpty();
	}
}
