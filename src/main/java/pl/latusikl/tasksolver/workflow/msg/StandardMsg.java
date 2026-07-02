package pl.latusikl.tasksolver.workflow.msg;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonDeserialize //Required to avoid deserialization loop with custom deserializer on base type
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class StandardMsg extends BaseMsg
{
	private String content;

	@Builder
	public StandardMsg(final Role role, final List<MsgToolCall> toolCalls, final String toolCallId, final String name,
	                   final String content)
	{
		super(role, toolCalls, toolCallId, name);
		this.content = content;
	}

	@Override
	public String getContentForUsr()
	{
		return content;
	}
}
