package pl.latusikl.tasksolver.workflow.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.core.convert.ConversionService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.dto.SessionCreationRequestDto;
import pl.latusikl.tasksolver.workflow.dto.SessionResponseDto;
import pl.latusikl.tasksolver.workflow.service.SessionService;

@Validated
@RestController
@RequestMapping("/sessions")
@RequiredArgsConstructor
public class SessionController
{
	private final SessionService sessionService;
	private final ConversionService conversionService;

	@PostMapping
	public ResponseEntity<Void> createSessionWithOrchestrator(@RequestBody @Valid final SessionCreationRequestDto request)
	{
		final OrchestratedSession orchestratedSession = sessionService.createWithOrchestrator(request.agentName());

		final URI location = MvcUriComponentsBuilder.fromMethodName(SessionController.class, "getSession", orchestratedSession.session().getId())
		                                            .build()
		                                            .toUri();


		return ResponseEntity.created(location).build();
	}


	@GetMapping("/{id}")
	public ResponseEntity<SessionResponseDto> getSession(@PathVariable final UUID id)
	{
		final OrchestratedSession sessionWithOrchestrator = sessionService.getSessionWithOrchestrator(id);
		final SessionResponseDto responseBody = conversionService.convert(sessionWithOrchestrator, SessionResponseDto.class);
		return ResponseEntity.ok(responseBody);
	}
}
