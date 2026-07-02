package pl.latusikl.tasksolver.scripting;

import java.io.IOException;
import java.util.Optional;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotAccess;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.ResourceLimits;
import org.graalvm.polyglot.Value;
import org.graalvm.polyglot.io.IOAccess;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class JsScriptService
{
	private static final String JS_LANG = "js";
	private static final String JS_IIFE_WRAPPER_TMPL = "(() => { %s })()";
	private static final String SCRIPT_STDOUT_PREFIX_TMPL = "Script - %s - stdout";
	private static final String SCRIPT_STDERR_PREFIX_TMPL = "Script - %s - stderr";

	private final ScriptEngine scriptEngine;

	public ScriptExecutionResult run(final String content, final String scriptId)
	{
		try (final var stdOut = new CapturingSanitizingLogOutputStream(SCRIPT_STDOUT_PREFIX_TMPL.formatted(scriptId));
		     final var stdErr = new CapturingSanitizingLogOutputStream(SCRIPT_STDERR_PREFIX_TMPL.formatted(scriptId));
		     final var execCtx = createContextForScript(stdOut, stdErr))
		{
			try
			{
				final Optional<String> result = runScriptLogic(execCtx, content, scriptId);
				stdOut.flush();
				stdErr.flush();
				return new ScriptExecutionResult(result, stdOut.getCaptured(), stdErr.getCaptured(), stdOut.isTruncated(), stdErr.isTruncated());
			}
			catch (final ScriptingException ex)
			{
				stdOut.flush();
				stdErr.flush();
				throw new ScriptingException(ex.getMessage(), ex.getCause(),
						stdOut.getCaptured(), stdErr.getCaptured(),
						stdOut.isTruncated(), stdErr.isTruncated());
			}
		}
		catch (final IOException e)
		{
			throw new ScriptingException("Failed to instantiate output streams!", e);
		}
	}

	private Optional<String> runScriptLogic(final Context execCtx, final String content, final String scriptId)
	{
		try
		{
			final String wrappedScript = JS_IIFE_WRAPPER_TMPL.formatted(content);
			final Value value = execCtx.eval(JS_LANG, wrappedScript);

			if (value.isNull())
			{
				return Optional.empty();
			}

			if (value.hasMembers() || value.hasArrayElements())
			{
				final Value jsonObjectValue = execCtx.eval(JS_LANG, "JSON.stringify").execute(value);
				return Optional.ofNullable(jsonObjectValue.asString());
			}

			return Optional.of(value.toString());
		}
		catch (final IllegalArgumentException | IllegalStateException e)
		{
			throw new ScriptingException("Failed to execute script with id: " + scriptId, e);
		}
		catch (final PolyglotException e)
		{
			throw new ScriptingException(buildPolyglotMessage(scriptId, e), e);
		}
	}

	private Context createContextForScript(final CapturingSanitizingLogOutputStream stdOut, final CapturingSanitizingLogOutputStream errOut)
	{
		return Context.newBuilder(JS_LANG)
		              .engine(scriptEngine.getEngine())
		              .allowAllAccess(false)
		              .allowCreateProcess(false)
		              .allowCreateThread(false)
		              .allowExperimentalOptions(false)
		              .allowHostClassLoading(false)
		              .allowInnerContextOptions(false)
		              .allowIO(IOAccess.NONE)
		              .allowNativeAccess(false)
		              .allowPolyglotAccess(PolyglotAccess.NONE)
		              .allowValueSharing(false)
		              .err(errOut)
		              .out(stdOut)
		              .resourceLimits(ResourceLimits.newBuilder()
		                                            .statementLimit(2000, null)
		                                            .build())
		              .build();
	}

	private String buildPolyglotMessage(final String scriptId, final PolyglotException e)
	{
		final String reason = resolveReason(e);
		final String detail = resolveGuestDetail(e);
		return "Script [%s] %s %s".formatted(scriptId, reason, detail);
	}

	private String resolveReason(final PolyglotException e)
	{
		if (e.isSyntaxError() && e.isIncompleteSource())
		{
			return "is incomplete (unclosed block?)";
		}
		else if (e.isSyntaxError())
		{
			return "has a syntax error";
		}
		else if (e.isResourceExhausted())
		{
			return "exceeded resource limits";
		}
		else if (e.isCancelled())
		{
			return "was cancelled";
		}
		else if (e.isInterrupted())
		{
			return "was interrupted";
		}
		else if (e.isExit())
		{
			return "attempted to exit with code " + e.getExitStatus();
		}
		else if (e.isGuestException())
		{
			return "threw an exception";
		}
		else if (e.isHostException())
		{
			return "caused a host error";
		}
		else if (e.isInternalError())
		{
			return "caused an internal engine error";
		}
		else
		{
			return "failed";
		}
	}

	private String resolveGuestDetail(final PolyglotException e)
	{
		try
		{
			final Value guestObj = e.getGuestObject();
			if (guestObj != null && !guestObj.isNull())
			{
				return ": " + guestObj;
			}
			return e.getMessage() != null ? ": " + e.getMessage() : "";
		}
		catch (final Exception ex)
		{
			log.warn("Failed to resolve guest exception details", ex);
			return "No details provided";
		}
	}
}
