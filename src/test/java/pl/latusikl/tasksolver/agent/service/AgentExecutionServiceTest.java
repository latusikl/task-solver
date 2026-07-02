package pl.latusikl.tasksolver.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.convert.ConversionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceExecutionException;
import pl.latusikl.tasksolver.agent.model.AgentInstanceOutput;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.agent.model.InstanceExecutionCtx;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceExecutor;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;
import pl.latusikl.tasksolver.aiclient.AiClient;
import pl.latusikl.tasksolver.aiclient.converter.BaseMsgToChatCompletionDtoMapper;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionResponse;
import pl.latusikl.tasksolver.aiclient.dto.completions.Choice;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.sse.model.LogEmitterContext;
import pl.latusikl.tasksolver.stats.service.SessionStatsService;
import pl.latusikl.tasksolver.tools.api.ToolService;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolCallSseEvent;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.entity.MessageEntity;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.MsgFunctionCall;
import pl.latusikl.tasksolver.workflow.msg.MsgToolCall;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import pl.latusikl.tasksolver.workflow.service.MessageService;

@ExtendWith(MockitoExtension.class)
class AgentExecutionServiceTest
{
	@Mock
	private AiClient aiClient;

	@Mock
	private ToolService toolService;

	@Mock
	private MessageService messageService;

	@Mock
	private AgentService agentService;

	@Mock
	private AgentInstanceService agentInstanceService;

	@Mock
	private SessionStatsService tokenStatisticsService;

	@Mock
	private ConversionService conversionService;

	@Mock
	private BaseMsgToChatCompletionDtoMapper chatMsgConverter;

	@Mock
	private AuditLogger auditLogger;

	@InjectMocks
	private AgentInstanceExecutor agentExecutionService;

	private AgentEntity testAgent;
	private AgentInstanceEntity testInstance;
	private UUID instanceId;
	private UUID agentId;
	private UUID sessionId;
	private InstanceExecutionCtx testInputData;
	private StandardMsg userMessage;

	@BeforeEach
	void setUp()
	{
		agentId = UUID.randomUUID();
		instanceId = UUID.randomUUID();
		sessionId = UUID.randomUUID();

		testAgent = AgentEntity.builder()
		                       .id(agentId)
		                       .name("test-agent")
		                       .shortDescription("Test description")
		                       .systemPrompt("You are a test agent")
		                       .toolNames(List.of())
		                       .aiModel("test-model")
		                       .operationsLimit(5)
		                       .build();

		testInstance = AgentInstanceEntity.builder()
		                                  .id(instanceId)
		                                  .sessionId(sessionId)
		                                  .agentId(agentId)
		                                  .state(AgentInstanceState.RUNNING)
		                                  .systemPrompt("You are a test agent")
		                                  .build();

		userMessage = StandardMsg.builder()
		                         .role(BaseMsg.Role.USER)
		                         .content("Hello agent")
		                         .build();
		testInputData = new InstanceExecutionCtx(sessionId, instanceId, agentId, userMessage, new LogEmitterContext(sessionId));
	}

	@Test
	void shouldCompleteSuccessfully_whenAiStops()
	{
		// given
		final StandardMsg responseMessage = StandardMsg.builder()
		                                               .role(BaseMsg.Role.ASSISTANT)
		                                               .content("Hello! How can I help you?")
		                                               .build();

		final ChatCompletionResponse completionResponse = new ChatCompletionResponse(
				"chatcmpl-123",
				"chat.completion",
				123456789L,
				"test-model",
				List.of(new Choice(0, responseMessage, "stop")),
				null
		);

		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello agent").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);
		when(chatMsgConverter.map(any(List.class), any(List.class), any(String.class), any(UUID.class)))
				.thenReturn(ChatCompletionRequest.builder().build());
		when(aiClient.sendCompletion(any(), any(UUID.class))).thenReturn(ResponseEntity.ok(completionResponse));

		// when
		final AgentInstanceOutput result = agentExecutionService.execSync(testInputData);

		// then
		assertEquals("Hello! How can I help you?", result.message());
		assertEquals(sessionId, result.sessionId());
		assertEquals(instanceId, result.agentInstanceId());
		verify(tokenStatisticsService).emitTokenStats(any());
	}

	@Test
	void shouldProcessToolsAndContinue_whenToolCallsRequired()
	{
		// given
		final MsgToolCall toolCall = new MsgToolCall("call-1", "function", new MsgFunctionCall("test_tool", "{}"));
		final StandardMsg toolCallMessage = StandardMsg.builder()
		                                               .role(BaseMsg.Role.ASSISTANT)
		                                               .toolCalls(List.of(toolCall))
		                                               .build();

		final StandardMsg finalMessage = StandardMsg.builder()
		                                            .role(BaseMsg.Role.ASSISTANT)
		                                            .content("Task completed")
		                                            .build();

		final ChatCompletionResponse toolCallResponse = new ChatCompletionResponse(
				"chatcmpl-123", "chat.completion", 123456789L, "test-model",
				List.of(new Choice(0, toolCallMessage, "tool_calls")), null
		);

		final ChatCompletionResponse finalResponse = new ChatCompletionResponse(
				"chatcmpl-124", "chat.completion", 123456790L, "test-model",
				List.of(new Choice(0, finalMessage, "stop")), null
		);

		final ToolResponse toolResponse = ToolResponse.ok("Tool executed");
		final ToolCallResponse toolCallResp = new ToolCallResponse(toolResponse, "call-1", AgentLoopState.TOOL_CONTINUE);

		final StandardMsg toolResponseMessage = StandardMsg.builder()
		                                                   .role(BaseMsg.Role.TOOL)
		                                                   .content("{}")
		                                                   .toolCallId("call-1")
		                                                   .build();

		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);
		when(chatMsgConverter.map(any(List.class), any(List.class), any(String.class), any(UUID.class)))
				.thenReturn(ChatCompletionRequest.builder().build());
		when(aiClient.sendCompletion(any(), any(UUID.class)))
				.thenReturn(ResponseEntity.ok(toolCallResponse))
				.thenReturn(ResponseEntity.ok(finalResponse));
		when(toolService.callTools(any())).thenReturn(List.of(toolCallResp));
		when(conversionService.convert(any(ToolCallResponse.class), eq(StandardMsg.class))).thenReturn(toolResponseMessage);

		// when
		final AgentInstanceOutput result = agentExecutionService.execSync(testInputData);

		// then
		assertEquals("Task completed", result.message());
		verify(toolService).callTools(any());
		verify(tokenStatisticsService, times(2)).emitTokenStats(any());
	}

	@Test
	void shouldThrowException_whenToolCallLimitReached()
	{
		// given
		testAgent = AgentEntity.builder()
		                       .id(agentId)
		                       .name("test-agent")
		                       .shortDescription("Test description")
		                       .systemPrompt("You are a test agent")
		                       .toolNames(List.of())
		                       .aiModel("test-model")
		                       .operationsLimit(1)
		                       .build();

		final MsgToolCall toolCall = new MsgToolCall("call-1", "function", new MsgFunctionCall("test_tool", "{}"));
		final StandardMsg toolCallMessage = StandardMsg.builder()
		                                               .role(BaseMsg.Role.ASSISTANT)
		                                               .toolCalls(List.of(toolCall))
		                                               .build();

		final ChatCompletionResponse toolCallResponse = new ChatCompletionResponse(
				"chatcmpl-123", "chat.completion", 123456789L, "test-model",
				List.of(new Choice(0, toolCallMessage, "tool_calls")), null
		);

		final ToolResponse toolResponse = ToolResponse.ok("Tool executed");
		final ToolCallResponse toolCallResp = new ToolCallResponse(toolResponse, "call-1", AgentLoopState.TOOL_CONTINUE);

		final StandardMsg toolResponseMessage = StandardMsg.builder()
		                                                   .role(BaseMsg.Role.TOOL)
		                                                   .content("{}")
		                                                   .toolCallId("call-1")
		                                                   .build();

		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);
		when(chatMsgConverter.map(any(List.class), any(List.class), any(String.class), any(UUID.class)))
				.thenReturn(ChatCompletionRequest.builder().build());
		when(aiClient.sendCompletion(any(), any(UUID.class))).thenReturn(ResponseEntity.ok(toolCallResponse));
		when(toolService.callTools(any())).thenReturn(List.of(toolCallResp));
		when(conversionService.convert(any(ToolCallResponse.class), eq(StandardMsg.class))).thenReturn(toolResponseMessage);

		// when & then
		final AgentInstanceExecutionException exception = assertThrows(AgentInstanceExecutionException.class,
				() -> agentExecutionService.execSync(testInputData));
		assertTrue(exception.getMessage().toLowerCase().contains("limit"));
	}

	@Test
	void shouldThrowException_whenAiReturnsError()
	{
		// given
		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);
		when(chatMsgConverter.map(any(List.class), any(List.class), any(String.class), any(UUID.class)))
				.thenReturn(ChatCompletionRequest.builder().build());
		when(aiClient.sendCompletion(any(), any(UUID.class))).thenReturn(
				ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build());

		// when & then
		assertThrows(AgentInstanceExecutionException.class, () -> agentExecutionService.execSync(testInputData));
	}

	@Test
	void shouldThrowException_whenInstanceNotInRunningState()
	{
		// given
		testInstance.setState(AgentInstanceState.FAILED);

		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);

		// when & then
		assertThrows(AgentInstanceExecutionException.class, () -> agentExecutionService.execSync(testInputData));
		verify(aiClient, never()).sendCompletion(any(), any(UUID.class));
	}

	@Test
	void shouldEmitToolMsgPerCallBeforeToolExecution_andResultMsgAfter()
	{
		// given
		final EmitterCtx emitterContext = Mockito.mock(EmitterCtx.class);
		final InstanceExecutionCtx input = new InstanceExecutionCtx(sessionId, instanceId, agentId, userMessage, emitterContext);

		final MsgToolCall callA = new MsgToolCall("call-a", "function",
				new MsgFunctionCall("tool_a", "{\"q\":\"hi\"}"));
		final MsgToolCall callB = new MsgToolCall("call-b", "function",
				new MsgFunctionCall("tool_b", "{\"n\":42}"));
		final StandardMsg toolCallMessage = StandardMsg.builder()
		                                               .role(BaseMsg.Role.ASSISTANT)
		                                               .toolCalls(List.of(callA, callB))
		                                               .build();
		final StandardMsg finalMessage = StandardMsg.builder()
		                                            .role(BaseMsg.Role.ASSISTANT)
		                                            .content("Done")
		                                            .build();

		final ChatCompletionResponse toolCallResponse = new ChatCompletionResponse(
				"chatcmpl-a", "chat.completion", 1L, "test-model",
				List.of(new Choice(0, toolCallMessage, "tool_calls")), null);
		final ChatCompletionResponse finalResponse = new ChatCompletionResponse(
				"chatcmpl-b", "chat.completion", 2L, "test-model",
				List.of(new Choice(0, finalMessage, "stop")), null);

		final ToolResponse okResp = ToolResponse.ok("ok");
		final ToolCallResponse respA = new ToolCallResponse(okResp, "call-a", AgentLoopState.TOOL_CONTINUE);
		final ToolCallResponse respB = new ToolCallResponse(okResp, "call-b", AgentLoopState.TOOL_CONTINUE);

		final StandardMsg toolMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.TOOL)
		                                       .content("{}")
		                                       .toolCallId("call-a")
		                                       .build();
		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);
		when(chatMsgConverter.map(any(List.class), any(List.class), any(String.class), any(UUID.class)))
				.thenReturn(ChatCompletionRequest.builder().build());
		when(aiClient.sendCompletion(any(), any(UUID.class)))
				.thenReturn(ResponseEntity.ok(toolCallResponse))
				.thenReturn(ResponseEntity.ok(finalResponse));
		when(toolService.callTools(any())).thenReturn(List.of(respA, respB));
		when(conversionService.convert(any(ToolCallResponse.class), eq(StandardMsg.class))).thenReturn(toolMsg);

		// when
		agentExecutionService.execSync(input);

		// then — both TOOL_MSG events are emitted before callTools, and TOOL_RESULT_MSG events after
		final InOrder inOrder = Mockito.inOrder(emitterContext, toolService);
		final ArgumentCaptor<Object> toolMsgCaptor = ArgumentCaptor.forClass(Object.class);

		inOrder.verify(emitterContext, times(2)).send(eq(EventType.TOOL_MSG), eq(instanceId), toolMsgCaptor.capture());
		inOrder.verify(toolService).callTools(any());
		inOrder.verify(emitterContext).send(eq(EventType.TOOL_RESULT_MSG), eq(instanceId), eq(respA));
		inOrder.verify(emitterContext).send(eq(EventType.TOOL_RESULT_MSG), eq(instanceId), eq(respB));

		final List<Object> capturedToolMsgs = toolMsgCaptor.getAllValues();
		assertEquals(2, capturedToolMsgs.size());

		final ToolCallSseEvent first = (ToolCallSseEvent) capturedToolMsgs.get(0);
		assertEquals("call-a", first.callId());
		assertEquals("tool_a", first.toolName());
		assertInstanceOf(String.class, first.arguments());

		final ToolCallSseEvent second = (ToolCallSseEvent) capturedToolMsgs.get(1);
		assertEquals("call-b", second.callId());
		assertEquals("tool_b", second.toolName());
		assertInstanceOf(String.class, second.arguments());
	}

	@Test
	void shouldFallBackToRawString_whenToolCallArgumentsAreMalformedJson()
	{
		// given
		final EmitterCtx emitterContext = Mockito.mock(EmitterCtx.class);
		final InstanceExecutionCtx input = new InstanceExecutionCtx(sessionId, instanceId, agentId, userMessage, emitterContext);

		final String malformed = "{not json";
		final MsgToolCall toolCall = new MsgToolCall("call-1", "function",
				new MsgFunctionCall("test_tool", malformed));
		final StandardMsg toolCallMessage = StandardMsg.builder()
		                                               .role(BaseMsg.Role.ASSISTANT)
		                                               .toolCalls(List.of(toolCall))
		                                               .build();
		final StandardMsg finalMessage = StandardMsg.builder()
		                                            .role(BaseMsg.Role.ASSISTANT)
		                                            .content("Done")
		                                            .build();

		final ChatCompletionResponse toolCallResponse = new ChatCompletionResponse(
				"chatcmpl-a", "chat.completion", 1L, "test-model",
				List.of(new Choice(0, toolCallMessage, "tool_calls")), null);
		final ChatCompletionResponse finalResponse = new ChatCompletionResponse(
				"chatcmpl-b", "chat.completion", 2L, "test-model",
				List.of(new Choice(0, finalMessage, "stop")), null);

		final ToolResponse okResp = ToolResponse.ok("ok");
		final ToolCallResponse callResp = new ToolCallResponse(okResp, "call-1", AgentLoopState.TOOL_CONTINUE);

		final StandardMsg toolMsg = StandardMsg.builder()
		                                       .role(BaseMsg.Role.TOOL)
		                                       .content("{}")
		                                       .toolCallId("call-1")
		                                       .build();
		final MessageEntity savedUserMsg = MessageEntity.builder()
		                                                .sessionId(sessionId)
		                                                .agentInstanceId(instanceId)
		                                                .content(userMessage)
		                                                .build();

		when(agentInstanceService.getById(instanceId)).thenReturn(testInstance);
		when(agentService.getById(agentId)).thenReturn(testAgent);
		when(messageService.getMessagesForAgentInstance(instanceId)).thenReturn(List.of(
				MessageEntity.builder()
				             .sessionId(sessionId)
				             .agentInstanceId(instanceId)
				             .content(StandardMsg.builder().role(BaseMsg.Role.USER).content("Hello").build())
				             .build()
		));
		when(messageService.saveMessage(any(BaseMsg.class), eq(sessionId), eq(instanceId))).thenReturn(savedUserMsg);
		when(chatMsgConverter.map(any(List.class), any(List.class), any(String.class), any(UUID.class)))
				.thenReturn(ChatCompletionRequest.builder().build());
		when(aiClient.sendCompletion(any(), any(UUID.class)))
				.thenReturn(ResponseEntity.ok(toolCallResponse))
				.thenReturn(ResponseEntity.ok(finalResponse));
		when(toolService.callTools(any())).thenReturn(List.of(callResp));
		when(conversionService.convert(any(ToolCallResponse.class), eq(StandardMsg.class))).thenReturn(toolMsg);

		// when — must not throw despite malformed JSON
		final AgentInstanceOutput result = agentExecutionService.execSync(input);

		// then
		assertEquals("Done", result.message());
		final ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
		verify(emitterContext, times(1)).send(eq(EventType.TOOL_MSG), eq(instanceId), captor.capture());
		final ToolCallSseEvent emitted = (ToolCallSseEvent) captor.getValue();
		assertEquals(malformed, emitted.arguments());
		verify(toolService).callTools(any());
	}
}
