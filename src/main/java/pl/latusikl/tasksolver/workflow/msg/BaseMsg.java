package pl.latusikl.tasksolver.workflow.msg;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;

import tools.jackson.databind.annotation.JsonDeserialize;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@JsonDeserialize(using = BaseMsgDeserializer.class)
@JsonInclude(JsonInclude.Include.NON_NULL)
@NoArgsConstructor
@Getter
@EqualsAndHashCode
public abstract class BaseMsg
{
	protected Role role;

	@JsonProperty("tool_calls")
	protected List<MsgToolCall> toolCalls;

	@JsonProperty("tool_call_id")
	protected String toolCallId;

	protected String name;

	protected BaseMsg(final Role role, final List<MsgToolCall> toolCalls, final String toolCallId, final String name)
	{
		this.role = role;
		this.toolCalls = toolCalls;
		this.toolCallId = toolCallId;
		this.name = name;
	}

	public abstract String getContentForUsr();

	public enum Role
	{
		USER("user"), SYSTEM("system"), DEVELOPER("developer"), ASSISTANT("assistant"), TOOL("tool");

		private final String code;

		Role(final String code)
		{
			this.code = code;
		}

		@JsonValue
		public String getCode()
		{
			return code;
		}
	}
}
