package pl.latusikl.tasksolver.tools.impl.dto;

public record JsScriptToolResultDto(String result,
                                    String stdout,
                                    String stderr,
                                    boolean stdoutTruncated,
                                    boolean stderrTruncated)
{
}
