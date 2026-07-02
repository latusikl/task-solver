package pl.latusikl.tasksolver.logging;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class UserFriendlyMsgTest
{

	@Test
	void shouldBuildSimpleMessageWithTitle()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TEST TITLE").end();

		assertNotNull(result);
		assertTrue(result.contains("║ TEST TITLE"));
		assertTrue(result.startsWith("\n╔══════════════════════════════════════════════════════════════════════════════"));
		assertTrue(result.endsWith("╚══════════════════════════════════════════════════════════════════════════════"));
	}

	@Test
	void shouldBuildMessageWithMultipleLines()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .line("First line")
		                         .line("Second line")
		                         .line("Third line")
		                         .end();

		assertTrue(result.contains("║ First line"));
		assertTrue(result.contains("║ Second line"));
		assertTrue(result.contains("║ Third line"));
	}

	@Test
	void shouldAddSectionBreak()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .line("Before break")
		                         .sectionBreak()
		                         .line("After break")
		                         .end();

		assertTrue(result.contains("╠──────────────────────────────────────────────────────────────────────────────"));
		assertTrue(result.contains("║ Before break"));
		assertTrue(result.contains("║ After break"));
	}

	@Test
	void shouldFormatParamLineWithString()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .paramLine("Parameter", "value")
		                         .end();

		assertTrue(result.contains("║ Parameter: value"));
	}

	@Test
	void shouldFormatParamLineWithObject()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);
		final Map<String, String> data = new HashMap<>();
		data.put("key1", "value1");
		data.put("key2", "value2");

		final String result = msg.title("TITLE")
		                         .paramLine("Data", data)
		                         .end();

		assertTrue(result.contains("║ Data:"));
		assertTrue(result.contains("\"key1\""));
		assertTrue(result.contains("\"value1\""));
	}

	@Test
	void shouldTruncateLongStringParams()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);
		final String longString = "a".repeat(600);

		final String result = msg.title("TITLE")
		                         .paramLine("LongParam", longString)
		                         .end();

		assertTrue(result.contains("... [truncated, total length: 600 chars]"));
		assertFalse(result.contains("aaaaaa".repeat(100)));
	}

	@Test
	void shouldFormatAgentParam()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .agentParam("TestAgent")
		                         .end();

		assertTrue(result.contains("║ Agent: TestAgent"));
	}

	@Test
	void shouldFormatAgentInstanceParam()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .agentInstanceParam("agent-123")
		                         .end();

		assertTrue(result.contains("║ Agent Instance ID: agent-123"));
	}

	@Test
	void shouldFormatSessionParam()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .sessionParam("session-456")
		                         .end();

		assertTrue(result.contains("║ Session ID: session-456"));
	}

	@Test
	void shouldFormatToolParam()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .toolParam("MyTool", "tool-789")
		                         .end();

		assertTrue(result.contains("║ Tool: MyTool (ID: tool-789)"));
	}

	@Test
	void shouldIncludeThreadParam()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .threadParam()
		                         .end();

		assertTrue(result.contains("║ Thread: "));
		assertTrue(result.contains(Thread.currentThread().getName()));
	}

	@Test
	void shouldChainMultipleMethodCalls()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("COMPLEX MESSAGE")
		                         .sessionParam("sess-123")
		                         .agentParam("Agent1")
		                         .sectionBreak()
		                         .paramLine("Status", "SUCCESS")
		                         .paramLine("Count", 42)
		                         .line("Additional info")
		                         .end();

		assertTrue(result.contains("║ COMPLEX MESSAGE"));
		assertTrue(result.contains("║ Session ID: sess-123"));
		assertTrue(result.contains("║ Agent: Agent1"));
		assertTrue(result.contains("║ Status: SUCCESS"));
		assertTrue(result.contains("║ Count: 42"));
		assertTrue(result.contains("║ Additional info"));
	}

	@Test
	void shouldHandleNullValues()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);

		final String result = msg.title("TITLE")
		                         .paramLine("NullParam", null)
		                         .end();

		assertTrue(result.contains("║ NullParam: [empty]"));
	}

	@Test
	void shouldFormatComplexObjectAsJson()
	{
		final AuditMsg msg = new UserFriendlyMsg(true);
		final Map<String, Object> complexData = new HashMap<>();
		complexData.put("name", "John");
		complexData.put("age", 30);
		complexData.put("tags", List.of("tag1", "tag2"));

		final String result = msg.title("TITLE")
		                         .paramLine("ComplexData", complexData)
		                         .end();

		assertTrue(result.contains("║ ComplexData:"));
		assertTrue(result.contains("\"name\""));
		assertTrue(result.contains("\"John\""));
		assertTrue(result.contains("\"age\""));
		assertTrue(result.contains("30"));
	}
}
