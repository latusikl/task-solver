package pl.latusikl.tasksolver.aiclient;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.annotation.JsonProperty;

import pl.latusikl.tasksolver.common.service.JsonSchemaGenerator;
import tools.jackson.databind.JsonNode;

class JsonSchemaServiceTest
{
	private JsonSchemaGenerator jsonSchemaService;

	@BeforeEach
	void setUp()
	{
		jsonSchemaService = new JsonSchemaGenerator();
	}

	@Test
	void shouldGenerateSchemaWithTypeObject()
	{
		final JsonNode schema = jsonSchemaService.generateSchema(SimpleRecord.class);

		assertThat(schema.get("type").asText()).isEqualTo("object");
	}

	@Test
	void shouldIncludePropertiesFromRecord()
	{
		final JsonNode schema = jsonSchemaService.generateSchema(SimpleRecord.class);

		assertThat(schema.get("properties")).isNotNull();
		assertThat(schema.get("properties").has("name")).isTrue();
		assertThat(schema.get("properties").has("value")).isTrue();
	}

	@Test
	void shouldSetAdditionalPropertiesFalse()
	{
		final JsonNode schema = jsonSchemaService.generateSchema(SimpleRecord.class);

		assertThat(schema.get("additionalProperties")).isNotNull();
		assertThat(schema.get("additionalProperties").asBoolean()).isFalse();
	}

	@Test
	void shouldRespectJsonPropertyAnnotation()
	{
		final JsonNode schema = jsonSchemaService.generateSchema(AnnotatedRecord.class);

		assertThat(schema.get("properties").has("sensor_type")).isTrue();
		assertThat(schema.get("properties").has("sensorType")).isFalse();
	}

	record SimpleRecord(String name, int value)
	{
	}

	record AnnotatedRecord(@JsonProperty("sensor_type") String sensorType)
	{
	}
}
