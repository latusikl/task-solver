package pl.latusikl.tasksolver.workflow.msg;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StandardMsgTest
{
	@Test
	void getContentForUsr_returnsContent()
	{
		final StandardMsg msg = StandardMsg.builder()
		                                   .role(BaseMsg.Role.USER)
		                                   .content("hello world")
		                                   .build();

		assertEquals("hello world", msg.getContentForUsr());
	}

	@Test
	void getContentForUsr_emptyContent_returnsEmptyString()
	{
		final StandardMsg msg = StandardMsg.builder()
		                                   .role(BaseMsg.Role.USER)
		                                   .content("")
		                                   .build();

		assertEquals("", msg.getContentForUsr());
	}
}
