package pl.latusikl.tasksolver.workflow.msg;

import java.util.List;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pl.latusikl.tasksolver.aiclient.dto.completions.TypedMsgContent;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonDeserialize //Required to avoid deserialization loop with custom deserializer on base type
@JsonInclude(JsonInclude.Include.NON_NULL)
@NoArgsConstructor
@Getter
@EqualsAndHashCode(callSuper = true)
public class TypedMsg extends BaseMsg
{
	private List<TypedMsgContent> content;

	@Builder
	public TypedMsg(final Role role, final List<MsgToolCall> toolCalls, final String toolCallId, final String name,
	                final List<TypedMsgContent> content)
	{
		super(role, toolCalls, toolCallId, name);
		this.content = content;
	}

	@Override
	public String getContentForUsr()
	{
		if (content == null || content.isEmpty())
		{
			return "";
		}
		else
		{
			return content.stream()
			              .map(TypedMsgContent::text)
			              .filter(text -> text != null && !text.isBlank())
			              .map(String::strip)
			              .map(text -> "<msg>" + text + "</msg>")
			              .collect(Collectors.joining(""));
		}
	}
}
