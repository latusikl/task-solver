package pl.latusikl.tasksolver.aiclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.aiclient.converter.BaseMsgToChatCompletionDtoMapper;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;

@ExtendWith(MockitoExtension.class)
class ChatMsgToChatCompletionRequestConverterTest
{
	private static final String TEST_MODEL = "test-model";

	@Mock
	private ToolRegistry toolRegistry;

	private BaseMsgToChatCompletionDtoMapper converter;

	@BeforeEach
	void setUp()
	{
		converter = new BaseMsgToChatCompletionDtoMapper(TEST_MODEL, toolRegistry);
	}

	@Test
	void shouldIncludeOnlyRequestedTools()
	{
		// given
		final List<String> toolNames = List.of("tool-a", "tool-b");
		final var defA = FunctionDefinition.builder().name("tool-a").description("A").build();
		final var defB = FunctionDefinition.builder().name("tool-b").description("B").build();
		when(toolRegistry.getDefinitions(toolNames)).thenReturn(List.of(defA, defB));

		final List<BaseMsg> messages = List.of(
				StandardMsg.builder().role(BaseMsg.Role.USER).content("hello").build()
		);

		// when
		final ChatCompletionRequest result = converter.map(messages, toolNames, UUID.randomUUID());

		// then
		assertEquals(2, result.tools().size());
		assertEquals("function", result.tools().get(0).type());
		assertEquals("tool-a", result.tools().get(0).function().name());
		assertEquals("tool-b", result.tools().get(1).function().name());
	}

	@Test
	void shouldReturnEmptyToolsList_whenToolNamesEmpty()
	{
		// given
		final List<String> toolNames = List.of();
		when(toolRegistry.getDefinitions(toolNames)).thenReturn(List.of());

		final List<BaseMsg> messages = List.of(
				StandardMsg.builder().role(BaseMsg.Role.USER).content("hello").build()
		);

		// when
		final ChatCompletionRequest result = converter.map(messages, toolNames, UUID.randomUUID());

		// then
		assertTrue(result.tools().isEmpty());
	}

	@Test
	void shouldSetModelCorrectly()
	{
		// given
		when(toolRegistry.getDefinitions(List.of())).thenReturn(List.of());

		final List<BaseMsg> messages = List.of(
				StandardMsg.builder().role(BaseMsg.Role.USER).content("hello").build()
		);

		// when
		final ChatCompletionRequest result = converter.map(messages, List.of(), UUID.randomUUID());

		// then
		assertEquals(TEST_MODEL, result.model());
	}

	@Test
	void shouldIncludeAllMessages()
	{
		// given
		when(toolRegistry.getDefinitions(List.of())).thenReturn(List.of());

		final var msg1 = StandardMsg.builder().role(BaseMsg.Role.SYSTEM).content("system").build();
		final var msg2 = StandardMsg.builder().role(BaseMsg.Role.USER).content("user").build();
		final List<BaseMsg> messages = List.of(msg1, msg2);

		// when
		final ChatCompletionRequest result = converter.map(messages, List.of(), UUID.randomUUID());

		// then
		assertEquals(2, result.messages().size());
		assertSame(msg1, result.messages().get(0));
		assertSame(msg2, result.messages().get(1));
	}
}
