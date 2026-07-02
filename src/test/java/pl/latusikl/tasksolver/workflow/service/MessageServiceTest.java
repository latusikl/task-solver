package pl.latusikl.tasksolver.workflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.workflow.entity.MessageEntity;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import pl.latusikl.tasksolver.workflow.repository.MessageRepository;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest
{
	@Mock
	private MessageRepository messageRepository;

	@InjectMocks
	private MessageService messageService;

	@Test
	void shouldSaveMessageEntityWithCorrectFieldsWhenSavingMessage()
	{
		final UUID sessionId = UUID.randomUUID();
		final UUID agentInstanceId = UUID.randomUUID();
		final StandardMsg msg = StandardMsg.builder().role(BaseMsg.Role.USER).content("hello").build();
		final MessageEntity expectedEntity = MessageEntity.builder()
		                                                  .id(UUID.randomUUID())
		                                                  .sessionId(sessionId)
		                                                  .agentInstanceId(agentInstanceId)
		                                                  .content(msg)
		                                                  .build();

		when(messageRepository.save(any(MessageEntity.class))).thenReturn(expectedEntity);

		final MessageEntity result = messageService.saveMessage(msg, sessionId, agentInstanceId);

		assertThat(result).isSameAs(expectedEntity);
		verify(messageRepository).save(argThat(entity ->
				sessionId.equals(entity.getSessionId())
						&& agentInstanceId.equals(entity.getAgentInstanceId())
						&& msg.equals(entity.getContent())));
	}

	@Test
	void shouldSaveAllMessageEntitiesWhenSavingMessageList()
	{
		final UUID sessionId = UUID.randomUUID();
		final UUID agentInstanceId = UUID.randomUUID();
		final StandardMsg msg1 = StandardMsg.builder().role(BaseMsg.Role.USER).content("a").build();
		final StandardMsg msg2 = StandardMsg.builder().role(BaseMsg.Role.ASSISTANT).content("b").build();
		final MessageEntity entity1 = MessageEntity.builder().id(UUID.randomUUID()).sessionId(sessionId).agentInstanceId(agentInstanceId).content(msg1).build();
		final MessageEntity entity2 = MessageEntity.builder().id(UUID.randomUUID()).sessionId(sessionId).agentInstanceId(agentInstanceId).content(msg2).build();

		when(messageRepository.saveAll(anyList())).thenReturn(List.of(entity1, entity2));

		final List<MessageEntity> result = messageService.saveMessage(List.of(msg1, msg2), sessionId, agentInstanceId);

		assertThat(result).hasSize(2);
		verify(messageRepository).saveAll(argThat(list -> ((java.util.List<?>) list).size() == 2));
	}

	@Test
	void shouldReturnUserRoleMessageWhenCallingToUserMessageContent()
	{
		final String content = "task input";

		final StandardMsg result = messageService.toUserMessageContent(content);

		assertThat(result.getRole()).isEqualTo(BaseMsg.Role.USER);
		assertThat(result.getContent()).isEqualTo(content);
		assertThat(result).isInstanceOf(StandardMsg.class);
		verifyNoInteractions(messageRepository);
	}

	@Test
	void shouldReturnSystemRoleMessageWhenCallingToSystemMessageContent()
	{
		final String content = "system instructions";

		final StandardMsg result = messageService.toSystemMessageContent(content);

		assertThat(result.getRole()).isEqualTo(BaseMsg.Role.SYSTEM);
		assertThat(result.getContent()).isEqualTo(content);
		verifyNoInteractions(messageRepository);
	}

	@Test
	void shouldReturnOrderedMessagesForAgentInstanceWhenFetching()
	{
		final UUID agentInstanceId = UUID.randomUUID();
		final MessageEntity entity1 = MessageEntity.builder().id(UUID.randomUUID()).build();
		final MessageEntity entity2 = MessageEntity.builder().id(UUID.randomUUID()).build();

		when(messageRepository.findAllByAgentInstanceIdOrderByCreatedAt(agentInstanceId))
				.thenReturn(List.of(entity1, entity2));

		final List<MessageEntity> result = messageService.getMessagesForAgentInstance(agentInstanceId);

		assertThat(result).containsExactly(entity1, entity2);
		verify(messageRepository).findAllByAgentInstanceIdOrderByCreatedAt(eq(agentInstanceId));
	}
}
