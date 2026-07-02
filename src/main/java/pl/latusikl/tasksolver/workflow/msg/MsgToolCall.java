package pl.latusikl.tasksolver.workflow.msg;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MsgToolCall(String id, String type, MsgFunctionCall function)
{
}
