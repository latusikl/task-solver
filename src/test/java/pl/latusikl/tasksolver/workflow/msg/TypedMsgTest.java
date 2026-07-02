package pl.latusikl.tasksolver.workflow.msg;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.aiclient.dto.completions.TypedMsgContent;

class TypedMsgTest
{
	@Test
	void getContentForUsr_singleTextPart_returnsWrapped()
	{
		final TypedMsg msg = TypedMsg.builder()
		                             .role(BaseMsg.Role.USER)
		                             .content(List.of(TypedMsgContent.builder().type(TypedMsgContent.MsgType.TEXT).text("hello").build()))
		                             .build();

		assertEquals("<msg>hello</msg>", msg.getContentForUsr());
	}

	@Test
	void getContentForUsr_multipleTextParts_returnsJoined()
	{
		final TypedMsg msg = TypedMsg.builder()
		                             .role(BaseMsg.Role.USER)
		                             .content(List.of(
				                             TypedMsgContent.builder().type(TypedMsgContent.MsgType.TEXT).text("first").build(),
				                             TypedMsgContent.builder().type(TypedMsgContent.MsgType.TEXT).text("second").build()
		                             ))
		                             .build();

		assertEquals("<msg>first</msg><msg>second</msg>", msg.getContentForUsr());
	}

	@Test
	void getContentForUsr_textWithLeadingAndTrailingWhitespace_stripsBeforeWrapping()
	{
		final TypedMsg msg = TypedMsg.builder()
		                             .role(BaseMsg.Role.USER)
		                             .content(List.of(TypedMsgContent.builder().type(TypedMsgContent.MsgType.TEXT).text("  trimmed  ").build()))
		                             .build();

		assertEquals("<msg>trimmed</msg>", msg.getContentForUsr());
	}

	@Test
	void getContentForUsr_emptyContentList_returnsEmptyString()
	{
		final TypedMsg msg = TypedMsg.builder()
		                             .role(BaseMsg.Role.USER)
		                             .content(List.of())
		                             .build();

		assertEquals("", msg.getContentForUsr());
	}

	@Test
	void getContentForUsr_blankTextPart_returnsEmptyString()
	{
		// Blank text is filtered out before wrapping, so nothing is produced.
		final TypedMsg msg = TypedMsg.builder()
		                             .role(BaseMsg.Role.USER)
		                             .content(List.of(TypedMsgContent.builder().type(TypedMsgContent.MsgType.TEXT).text("   ").build()))
		                             .build();

		assertEquals("", msg.getContentForUsr());
	}
}
