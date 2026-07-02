package pl.latusikl.tasksolver.tools.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.tools.api.dto.ToolResponseDto;
import pl.latusikl.tasksolver.tools.api.exception.ToolNotFoundException;

@RestController
@RequestMapping("/tools")
@RequiredArgsConstructor
public class ToolController
{
	private final ToolRegistry toolRegistry;

	@GetMapping("/{name}")
	public ResponseEntity<ToolResponseDto> getTool(@PathVariable final String name)
	{
		if (!toolRegistry.hasToolByName(name))
		{
			throw new ToolNotFoundException(name);
		}
		final var tool = toolRegistry.getFunctionTool(name);
		final var toolResponse = ToolResponseDto.builder()
		                                        .name(tool.definition().name())
		                                        .description(tool.summary())
		                                        .build();
		return ResponseEntity.ok(toolResponse);
	}
}
