package pl.latusikl.tasksolver.tools.api;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;
import pl.latusikl.tasksolver.workflow.msg.StandardMsg;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class ToolCallResponseToChatMessageConverter implements Converter<ToolCallResponse, StandardMsg>
{
	private final JsonMapper mapper;

	@Override
	public StandardMsg convert(final ToolCallResponse toolCallResponse)
	{
		return StandardMsg.builder()
		                  .role(BaseMsg.Role.TOOL)
		                  .toolCallId(toolCallResponse.callId())
		                  .content(mapper.writeValueAsString(toolCallResponse.response()))
		                  .build();
	}
}
