package pl.latusikl.tasksolver.workflow.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.workflow.entity.MessageEntity;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import pl.latusikl.tasksolver.workflow.repository.MessageRepository;

@Service
@RequiredArgsConstructor
public class MessageService
{
	private final MessageRepository messageRepository;

	private StandardMsg toStandardMsg(final BaseMsg.Role role, final String msg)
	{
		return StandardMsg.builder()
		                  .role(role)
		                  .content(msg)
		                  .build();
	}

	public MessageEntity saveMessage(final BaseMsg chatMessage, final UUID sessionId, final UUID agentInstanceId)
	{
		final var msgEntity = toEntity(chatMessage, sessionId, agentInstanceId);
		return messageRepository.save(msgEntity);
	}

	public List<MessageEntity> saveMessage(final List<? extends BaseMsg> chatMessages, final UUID sessionId,
	                                       final UUID agentInstanceId)
	{
		final var msgEntities = chatMessages.stream()
		                                    .map(chatMessage -> toEntity(chatMessage, sessionId, agentInstanceId))
		                                    .toList();

		return messageRepository.saveAll(msgEntities);
	}

	private MessageEntity toEntity(final BaseMsg chatMessage, final UUID sessionId, final UUID agentInstanceId)
	{
		return MessageEntity.builder()
		                    .sessionId(sessionId)
		                    .content(chatMessage)
		                    .agentInstanceId(agentInstanceId)
		                    .build();
	}

	public List<MessageEntity> getMessagesForAgentInstance(final UUID agentInstanceId)
	{
		return messageRepository.findAllByAgentInstanceIdOrderByCreatedAt(agentInstanceId);
	}

	public StandardMsg toSystemMessageContent(final String msgContent)
	{
		return toStandardMsg(BaseMsg.Role.SYSTEM, msgContent);
	}

	public StandardMsg toUserMessageContent(final String msgContent)
	{
		return toStandardMsg(BaseMsg.Role.USER, msgContent);
	}
}
