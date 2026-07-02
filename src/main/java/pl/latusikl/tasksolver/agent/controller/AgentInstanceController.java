package pl.latusikl.tasksolver.agent.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.agent.converter.AgInEntityToAgInResponseMapper;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreationDto;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceResponse;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;

@Validated
@RestController
@RequestMapping("/agent-instances")
@RequiredArgsConstructor
public class AgentInstanceController
{
	private final AgentInstanceService agentInstanceService;
	private final AgInEntityToAgInResponseMapper entityToResponseMapper;

	@PostMapping
	public ResponseEntity<AgentInstanceResponse> createInstance(@RequestBody @Valid final AgentInstanceCreationDto request)
	{
		final var instance = agentInstanceService.create(request);
		return ResponseEntity.status(HttpStatus.CREATED)
		                     .body(entityToResponseMapper.convert(instance));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AgentInstanceResponse> getInstance(@PathVariable final UUID id)
	{
		final AgentInstanceEntity instance = agentInstanceService.getById(id);
		return ResponseEntity.ok(entityToResponseMapper.convert(instance));
	}

	@PostMapping("/{id}/terminate")
	public ResponseEntity<AgentInstanceResponse> terminateInstance(@PathVariable final UUID id)
	{
		final var instance = agentInstanceService.terminate(id, "Manually terminated by user");
		return ResponseEntity.ok(entityToResponseMapper.convert(instance));
	}
}
