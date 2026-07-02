package pl.latusikl.tasksolver.scripting;

import java.util.Optional;

public record ScriptExecutionResult(Optional<String> result, String stdout, String stderr, boolean stdoutTruncated, boolean stderrTruncated)
{
}
