package pl.latusikl.tasksolver.scripting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.graalvm.polyglot.Context;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig
@Import(ScriptEngine.class)
class ScriptEngineTest
{
	@Autowired
	private ScriptEngine scriptEngine;

	@Test
	void shouldCreateEngineOnStartup()
	{
		// when / then
		assertThat(scriptEngine.getEngine().getLanguages()).containsKey("js");
		assertThat(scriptEngine.getEngine()).isNotNull();
	}

	@Test
	void shouldCloseEngineOnDestroy()
	{
		// given
		scriptEngine.preDestroy();

		// when / then — closed engine rejects new context creation
		assertThatThrownBy(() ->
				Context.newBuilder("js")
				       .engine(scriptEngine.getEngine())
				       .build())
				.isInstanceOf(IllegalStateException.class);
	}
}
