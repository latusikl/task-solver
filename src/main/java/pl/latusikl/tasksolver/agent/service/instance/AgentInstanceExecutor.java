package pl.latusikl.tasksolver.agent.service.instance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.core.convert.ConversionService;
import org.springframework.data.util.Pair;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceExecutionException;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.converter.BaseMsgToChatCompletionDtoMapper;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionResponse;
import pl.latusikl.tasksolver.aiclient.dto.completions.Choice;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;
import pl.latusikl.tasksolver.tools.api.ToolService;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolCallSseEvent;
import pl.latusikl.tasksolver.workflow.entity.MessageEntity;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.MsgToolCall;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import pl.latusikl.tasksolver.workflow.service.MessageService;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentInstanceExecutor
{
	private static final String MSG_CHOICE_STOP = "stop";
	private static final String MSG_CHOICE_CALL_TOOL = "tool_calls";

	private final AiClient aiClient;
	private final ToolService toolService;
	private final MessageService messageService;
	private final AgentService agentService;
	private final AgentInstanceService agentInstanceService;
	private final ConversionService conversionService;
	private final BaseMsgToChatCompletionDtoMapper toChatCompletionDtoMapper;
	private final SessionStatsService tokenStatisticsService;
	private final AuditLogger auditLogger;


	public AgentInstanceOutput execSync(final InstanceExecutionCtx ctx)
	{
		log.info("Starting synchronous execution for agent instance: {}", ctx.instanceId());
		ctx.emitterCtx().send(EventType.INFO, ctx.instanceId(), "Agent %s started running...".formatted(ctx.instanceId()));
		try
		{
			return execute(ctx);
		}
		catch (final Exception e)
		{
			log.error("Agent execution failed for instance {}", ctx.instanceId(), e);
			agentInstanceService.terminate(ctx.instanceId(), e.getMessage());
			ctx.emitterCtx().send(EventType.ERROR, ctx.instanceId(), "Agent execution failed: " + e.getMessage());
			throw e;
		}
	}

	@Async("agentExecutorPool")
	public CompletableFuture<AgentInstanceOutput> execAsync(final InstanceExecutionCtx ctx)
	{
		log.info("Starting async execution for agent instance: {}", ctx.instanceId());
		ctx.emitterCtx().send(EventType.INFO, ctx.instanceId(), "Agent %s started running...".formatted(ctx.instanceId()));
		try
		{
			return CompletableFuture.completedFuture(execute(ctx));
		}
		catch (final Exception e)
		{
			log.error("Agent execution failed for instance {}", ctx.instanceId(), e);
			agentInstanceService.terminate(ctx.instanceId(), e.getMessage());
			return CompletableFuture.failedFuture(e);
		}
	}


	private AgentInstanceOutput execute(final InstanceExecutionCtx ctx)
	{

		final AgentInstanceEntity instance = agentInstanceService.getById(ctx.instanceId());
		final AgentEntity agent = agentService.getById(instance.getAgentId());

		final List<BaseMsg> savedMessages = getExistingMessagesForAgentInstance(instance.getId());
		final List<BaseMsg> effectiveMessages;
		if (savedMessages.isEmpty())
		{
			effectiveMessages = saveInitialMessages(instance, ctx);
		}
		else
		{
			effectiveMessages = appendNewMessage(savedMessages, ctx);
		}

		return runAgentLoop(agent, effectiveMessages, ctx);
	}

	private List<BaseMsg> getExistingMessagesForAgentInstance(final UUID instanceId)
	{
		return messageService.getMessagesForAgentInstance(instanceId)
		                     .stream()
		                     .map(MessageEntity::getContent)
		                     .toList();
	}

	private List<BaseMsg> saveInitialMessages(final AgentInstanceEntity instance, final InstanceExecutionCtx ctx)
	{
		final BaseMsg systemMsg = messageService.toSystemMessageContent(instance.getSystemPrompt());
		final BaseMsg userInputMsg = ctx.usrInputMsg();

		final List<BaseMsg> savedMsgs = messageService.saveMessage(List.of(systemMsg, userInputMsg), ctx.sessionId(), ctx.instanceId())
		                                              .stream()
		                                              .map(MessageEntity::getContent)
		                                              .toList();

		ctx.emitterCtx().send(EventType.USER_MSG, instance.getId(), userInputMsg.getContentForUsr());

		return savedMsgs;
	}

	private List<BaseMsg> appendNewMessage(final List<BaseMsg> currentMsgContent, final InstanceExecutionCtx ctx)
	{
		final BaseMsg savedMsgContent = messageService.saveMessage(ctx.usrInputMsg(), ctx.sessionId(), ctx.instanceId()).getContent();

		ctx.emitterCtx().send(EventType.USER_MSG, ctx.instanceId(), savedMsgContent.getContentForUsr());

		final List<BaseMsg> updatedMessages = new ArrayList<>(currentMsgContent);
		updatedMessages.add(savedMsgContent);
		return updatedMessages;
	}

	private AgentInstanceOutput runAgentLoop(final AgentEntity agent, final List<BaseMsg> initialLoopMsg, final InstanceExecutionCtx ctx)
	{
		final List<BaseMsg> currMsgList = new ArrayList<>(initialLoopMsg);

		final int operationsLimit = agent.getOperationsLimit();
		final int currentOperationCounter = agentInstanceService.getById(ctx.instanceId()).getToolCallsCounter();

		for (int i = currentOperationCounter; i < operationsLimit; i++)
		{
			throwIfThreadInterrupted(ctx);
			throwIfInstanceNotRunning(ctx);

			final ChatCompletionRequest completionRequest = toChatCompletionDtoMapper.map(currMsgList, agent.getToolNames(), agent.getAiModel(), ctx.sessionId());
			final ChatCompletionResponse completionResponse = sendCompletionToModel(ctx, completionRequest);

			tokenStatisticsService.emitTokenStats(ctx.emitterCtx());

			final Choice choice = completionResponse.choices().getFirst();
			saveNewMessages(ctx, currMsgList, choice.message());

			switch (choice.finishReason())
			{
				case MSG_CHOICE_STOP ->
				{
					return new AgentInstanceOutput(ctx.sessionId(), ctx.instanceId(), choice.message().getContentForUsr(), AgentLoopState.AGENT_STOP);
				}
				case MSG_CHOICE_CALL_TOOL ->
				{
					ctx.emitterCtx().send(EventType.AGENT_MSG, ctx.instanceId(), choice.message().getContentForUsr());
					final List<ToolCallResponse> toolResponse = handleToolCall(ctx, choice);
					appendToolResponsesToChat(ctx, toolResponse, currMsgList);

					final Optional<ToolCallResponse> toolStopResponse = getResponseWithStopRequest(toolResponse);
					if (toolStopResponse.isPresent())
					{
						final ToolCallResponse stopResponse = toolStopResponse.get();
						return new AgentInstanceOutput(ctx.sessionId(), ctx.instanceId(), stopResponse.response().message(), stopResponse.response().data(), AgentLoopState.TOOL_STOP);
					}
				}
				default -> throw new AgentInstanceExecutionException("Unexpected finish reason from AI: " + choice.finishReason() + " for instance: " + ctx.instanceId());
			}
		}
		throw new AgentInstanceExecutionException("Operations limit reached for agent instance: " + ctx.instanceId());
	}

	private Optional<ToolCallResponse> getResponseWithStopRequest(final List<ToolCallResponse> toolResponses)
	{
		return toolResponses.stream()
		                    .filter(ToolCallResponse::isToolStop)
		                    .findFirst();
	}

	private void throwIfThreadInterrupted(final InstanceExecutionCtx ctx)
	{
		if (Thread.currentThread().isInterrupted())
		{
			throw new AgentInstanceExecutionException("Agent execution interrupted for instance: " + ctx.instanceId());
		}
	}

	private void throwIfInstanceNotRunning(final InstanceExecutionCtx ctx)
	{
		final AgentInstanceEntity instance = agentInstanceService.getById(ctx.instanceId());
		if (instance.getState() != AgentInstanceState.RUNNING)
		{
			throw new AgentInstanceExecutionException("Agent instance is not in RUNNING state: " + ctx.instanceId());
		}
	}

	private ChatCompletionResponse sendCompletionToModel(final InstanceExecutionCtx ctx, final ChatCompletionRequest completionRequestBody)
	{
		final ResponseEntity<ChatCompletionResponse> responseEntity;
		try
		{
			responseEntity = aiClient.sendCompletion(completionRequestBody, ctx.sessionId());
		}
		catch (final RestClientResponseException e)
		{
			log.error("API call error! Terminating agent instance: {}", ctx.instanceId(), e);
			throw new AgentInstanceExecutionException("AI API call failed for agent instance: " + ctx.instanceId());
		}

		if (responseEntity == null || responseEntity.getBody() == null || responseEntity.getBody().choices() == null || responseEntity.getBody().choices().isEmpty())
		{
			log.error("Invalid response from AI for instance: {}", ctx.instanceId());
			throw new AgentInstanceExecutionException("Invalid response from AI for instance: " + ctx.instanceId());
		}

		auditLogger.printApiResponse(responseEntity, ctx.sessionId());
		return responseEntity.getBody();
	}

	private void saveNewMessages(final InstanceExecutionCtx ctx, final List<BaseMsg> currMsgList, final BaseMsg... newMessages)
	{
		for (final BaseMsg newMsg : newMessages)
		{
			currMsgList.add(newMsg);
			messageService.saveMessage(newMsg, ctx.sessionId(), ctx.instanceId());
		}
	}

	private List<ToolCallResponse> handleToolCall(final InstanceExecutionCtx ctx, final Choice firstChoice)
	{
		emitToolCallsEvents(ctx, firstChoice);

		final List<Pair<MsgToolCall, ToolCallContext>> toolCallWithContextPairs = firstChoice.message().getToolCalls().stream()
		                                                                                     .map(msgToolCall -> Pair.of(msgToolCall, buildToolCallContext(msgToolCall, ctx)))
		                                                                                     .toList();
		return toolService.callTools(toolCallWithContextPairs);
	}

	private void emitToolCallsEvents(final InstanceExecutionCtx ctx, final Choice firstChoice)
	{
		for (final MsgToolCall msgToolCall : firstChoice.message().getToolCalls())
		{
			final var toolCalEvent = new ToolCallSseEvent(msgToolCall.id(), msgToolCall.function().name(), msgToolCall.function().arguments());
			ctx.emitterCtx().send(EventType.TOOL_MSG, ctx.instanceId(), toolCalEvent);
		}
	}

	ToolCallContext buildToolCallContext(final MsgToolCall msgToolCall, final InstanceExecutionCtx ctx)
	{
		return new ToolCallContext(ctx.sessionId(), ctx.instanceId(), ctx.agentId(), ctx.emitterCtx(), msgToolCall.id());
	}

	private void appendToolResponsesToChat(final InstanceExecutionCtx instanceCtx, final List<ToolCallResponse> toolResponses, final List<BaseMsg> currMsgList)
	{
		final BaseMsg[] newMessages = toolResponses.stream()
		                                           .map(toolResp -> conversionService.convert(toolResp, StandardMsg.class))
		                                           .map(BaseMsg.class::cast)
		                                           .toArray(BaseMsg[]::new);


		saveNewMessages(instanceCtx, currMsgList, newMessages);
		for (final ToolCallResponse response : toolResponses)
		{
			instanceCtx.emitterCtx().send(EventType.TOOL_RESULT_MSG, instanceCtx.instanceId(), response);
		}

	}
}
