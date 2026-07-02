package pl.latusikl.tasksolver.workflow.msg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;

import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.aiclient.dto.completions.TypedMsgContent;
import tools.jackson.databind.json.JsonMapper;

class BaseMsgPolymorphicSerializationTest
{
	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Test
	void standardMsg_serializeThenDeserialize_returnsSameStandardMsg()
	{
		final StandardMsg original = StandardMsg.builder()
		                                        .role(BaseMsg.Role.USER)
		                                        .content("hello world")
		                                        .build();

		final String json = jsonMapper.writeValueAsString(original);
		final BaseMsg deserialized = jsonMapper.readValue(json, BaseMsg.class);

		final StandardMsg result = assertInstanceOf(StandardMsg.class, deserialized);
		assertEquals(BaseMsg.Role.USER, result.getRole());
		assertEquals("hello world", result.getContent());
	}

	@Test
	void typedMsg_serializeThenDeserialize_returnsSameTypedMsg()
	{
		final TypedMsgContent content = TypedMsgContent.builder()
		                                               .type(TypedMsgContent.MsgType.TEXT)
		                                               .text("hi")
		                                               .build();
		final TypedMsg original = TypedMsg.builder()
		                                  .role(BaseMsg.Role.USER)
		                                  .content(List.of(content))
		                                  .build();

		final String json = jsonMapper.writeValueAsString(original);
		final BaseMsg deserialized = jsonMapper.readValue(json, BaseMsg.class);

		final TypedMsg result = assertInstanceOf(TypedMsg.class, deserialized);
		assertEquals(BaseMsg.Role.USER, result.getRole());
		assertEquals(List.of(content), result.getContent());
	}

	@Test
	void apiPayloadWithStringContent_deserializesAsStandardMsg()
	{
		final String apiJson = "{\"role\":\"user\",\"content\":\"hi\"}";

		final BaseMsg deserialized = jsonMapper.readValue(apiJson, BaseMsg.class);

		final StandardMsg result = assertInstanceOf(StandardMsg.class, deserialized);
		assertEquals("hi", result.getContent());
	}

	@Test
	void apiPayloadWithArrayContent_deserializesAsTypedMsg()
	{
		final String apiJson = "{\"role\":\"user\",\"content\":[{\"type\":\"text\",\"text\":\"hi\"}]}";

		final BaseMsg deserialized = jsonMapper.readValue(apiJson, BaseMsg.class);

		final TypedMsg result = assertInstanceOf(TypedMsg.class, deserialized);
		assertEquals(1, result.getContent().size());
		assertEquals("hi", result.getContent().getFirst().text());
	}

	@Test
	void messageWithoutContent_deserializesAsStandardMsg()
	{
		final String toolMsgJson = "{\"role\":\"tool\",\"tool_call_id\":\"abc\"}";

		final BaseMsg deserialized = jsonMapper.readValue(toolMsgJson, BaseMsg.class);

		assertInstanceOf(StandardMsg.class, deserialized);
		assertEquals(BaseMsg.Role.TOOL, deserialized.getRole());
		assertEquals("abc", deserialized.getToolCallId());
	}
}
