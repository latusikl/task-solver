package pl.latusikl.tasksolver.workflow.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.workflow.dto.SessionRestoreDto;
import pl.latusikl.tasksolver.workflow.exception.WorkflowRequestException;
import pl.latusikl.tasksolver.workflow.service.AgenticWorkflowService;

@Validated
@RestController
@RequestMapping("/workflow")
@RequiredArgsConstructor
public class AgenticWorkflowController
{
	private final AgenticWorkflowService workflowService;

	@PostMapping(value = "stream", consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	@ResponseStatus(HttpStatus.OK)
	SseEmitter resumeWorkflow(@RequestBody final String taskContent)
	{
		if (taskContent == null || taskContent.isBlank())
		{
			throw new WorkflowRequestException("Input text cannot be null or blank");
		}

		final var emitterCtx = workflowService.startAgenticWorkflow(taskContent);
		return emitterCtx.emitter();
	}

	@PostMapping(value = "/{sessionId}/continue", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	@ResponseStatus(HttpStatus.OK)
	SseEmitter resumeWorkflow(@PathVariable final UUID sessionId, @RequestBody @Valid final SessionRestoreDto restoreDto)
	{
		final var emitterCtx = workflowService.continueAgenticWorkflow(sessionId, restoreDto.userInput());
		return emitterCtx.emitter();
	}

}
