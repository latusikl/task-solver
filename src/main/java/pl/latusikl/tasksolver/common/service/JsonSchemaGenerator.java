package pl.latusikl.tasksolver.common.service;

import org.springframework.stereotype.Component;

import com.github.victools.jsonschema.generator.Option;
import com.github.victools.jsonschema.generator.OptionPreset;
import com.github.victools.jsonschema.generator.SchemaGenerator;
import com.github.victools.jsonschema.generator.SchemaGeneratorConfigBuilder;
import com.github.victools.jsonschema.generator.SchemaVersion;
import com.github.victools.jsonschema.module.jackson.JacksonSchemaModule;
import com.github.victools.jsonschema.module.jakarta.validation.JakartaValidationModule;

import tools.jackson.databind.JsonNode;

@Component
public class JsonSchemaGenerator
{
	private final SchemaGenerator generator;

	public JsonSchemaGenerator()
	{
		final SchemaGeneratorConfigBuilder configBuilder = new SchemaGeneratorConfigBuilder(SchemaVersion.DRAFT_2020_12,
				OptionPreset.PLAIN_JSON).with(Option.FORBIDDEN_ADDITIONAL_PROPERTIES_BY_DEFAULT)
		                                .with(new JacksonSchemaModule())
		                                .with(new JakartaValidationModule());
		this.generator = new SchemaGenerator(configBuilder.build());
	}

	public JsonNode generateSchema(final Class<?> targetClass)
	{
		return generator.generateSchema(targetClass);
	}
}
