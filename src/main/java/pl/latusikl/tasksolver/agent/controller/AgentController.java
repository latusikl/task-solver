package pl.latusikl.tasksolver.agent.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.core.convert.ConversionService;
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
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.dto.AgentResponse;
import pl.latusikl.tasksolver.agent.service.AgentService;

@Slf4j
@Validated
@RestController
@RequestMapping("/agents")
@RequiredArgsConstructor
public class AgentController
{
	private final AgentService agentService;
	private final ConversionService conversionService;

	@GetMapping
	//TODO Add Pagination - not needed for POC
	public ResponseEntity<List<AgentResponse>> listAgents()
	{
		final List<AgentResponse> agents = agentService.getAll()
		                                               .stream()
		                                               .map(entity -> conversionService.convert(entity, AgentResponse.class))
		                                               .toList();
		return ResponseEntity.ok(agents);
	}

	@GetMapping("/{id}")
	public ResponseEntity<AgentResponse> getAgentById(@PathVariable final UUID id)
	{
		final var agent = agentService.getById(id);
		return ResponseEntity.ok(conversionService.convert(agent, AgentResponse.class));
	}

	@PostMapping
	public ResponseEntity<AgentResponse> createAgent(@RequestBody @Valid final AgentDefinitionDto definition)
	{
		final var agent = agentService.createAgent(definition);
		return ResponseEntity.status(HttpStatus.CREATED)
		                     .body(conversionService.convert(agent, AgentResponse.class));
	}
}
