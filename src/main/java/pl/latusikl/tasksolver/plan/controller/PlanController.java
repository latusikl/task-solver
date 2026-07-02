package pl.latusikl.tasksolver.plan.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.service.PlanService;

@RestController
@RequestMapping("/plans")
@RequiredArgsConstructor
public class PlanController
{
	private final PlanService planService;

	@GetMapping("/{agentInstanceId}")
	public ResponseEntity<PlanDto> getPlan(@PathVariable final UUID agentInstanceId)
	{
		return ResponseEntity.ok(planService.read(agentInstanceId));
	}
}
