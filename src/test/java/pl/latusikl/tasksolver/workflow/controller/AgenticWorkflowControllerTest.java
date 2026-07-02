package pl.latusikl.tasksolver.workflow.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import pl.latusikl.tasksolver.agent.converter.AgentDefinitionToAgentEntityConverter;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.SseEmitterContext;
import pl.latusikl.tasksolver.workflow.exception.SessionNotFoundException;
import pl.latusikl.tasksolver.workflow.service.AgenticWorkflowService;

@WebMvcTest(value = AgenticWorkflowController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
class AgenticWorkflowControllerTest
{
	@MockitoBean
	private AgenticWorkflowService workflowService;

	@Autowired
	private MockMvc mockMvc;

	private EmitterCtx newContext(final UUID sessionId)
	{
		return new SseEmitterContext(sessionId, new AtomicInteger(0), new SseEmitter());
	}

	@Test
	void resumeWorkflow_returns200AndSseContentType() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(workflowService.startAgenticWorkflow("hello")).thenReturn(newContext(sessionId));

		// when / then
		mockMvc.perform(post("/workflow/stream")
				       .contentType(MediaType.TEXT_PLAIN)
				       .content("hello"))
		       .andExpect(status().isOk())
		       .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM));
	}

	@Test
	void resumeWorkflow_delegatesToWorkflowService() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(workflowService.startAgenticWorkflow("hello")).thenReturn(newContext(sessionId));

		// when
		mockMvc.perform(post("/workflow/stream")
				       .contentType(MediaType.TEXT_PLAIN)
				       .content("hello"))
		       .andExpect(status().isOk());

		// then
		verify(workflowService, times(1)).startAgenticWorkflow("hello");
	}

	@Test
	void resumeWorkflow_blankTaskDescription_returns400() throws Exception
	{
		// given — blank task description

		// when / then
		mockMvc.perform(post("/workflow/stream")
				       .contentType(MediaType.TEXT_PLAIN)
				       .content(" "))
		       .andExpect(status().isBadRequest());

		verifyNoInteractions(workflowService);
	}

	@Test
	void resumeWorkflow_missingTaskDescription_returns400() throws Exception
	{
		// given — empty task description

		// when / then
		mockMvc.perform(post("/workflow/stream")
				       .contentType(MediaType.TEXT_PLAIN)
				       .content(""))
		       .andExpect(status().isBadRequest());

		verifyNoInteractions(workflowService);
	}

	@Test
	void resumeWorkflow_workflowServiceThrows_returns5Xx() throws Exception
	{
		// given
		doThrow(new RuntimeException("kickoff failed"))
				.when(workflowService).startAgenticWorkflow("hello");

		// when / then
		mockMvc.perform(post("/workflow/stream")
				       .contentType(MediaType.TEXT_PLAIN)
				       .content("hello"))
		       .andExpect(status().is5xxServerError());
	}

	@Test
	void continue_validBody_invokesWorkflowWithUserInput() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(workflowService.continueAgenticWorkflow(sessionId, "resume now")).thenReturn(newContext(sessionId));

		// when
		mockMvc.perform(post("/workflow/" + sessionId + "/continue")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{\"userInput\":\"resume now\"}"))
		       .andExpect(status().isOk())
		       .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM));

		// then
		verify(workflowService, times(1)).continueAgenticWorkflow(sessionId, "resume now");
	}

	@Test
	void continue_blankUserInput_returnsBadRequest() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();

		// when / then
		mockMvc.perform(post("/workflow/" + sessionId + "/continue")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{\"userInput\":\"\"}"))
		       .andExpect(status().isBadRequest());

		verifyNoInteractions(workflowService);
	}

	@Test
	void continue_unknownSession_returnsNotFound() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(workflowService.continueAgenticWorkflow(sessionId, "hello again"))
				.thenThrow(new SessionNotFoundException("Session not found: " + sessionId));

		// when / then
		mockMvc.perform(post("/workflow/" + sessionId + "/continue")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{\"userInput\":\"hello again\"}"))
		       .andExpect(status().isNotFound());
	}
}
