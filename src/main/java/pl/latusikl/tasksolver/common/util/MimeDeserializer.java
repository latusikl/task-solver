package pl.latusikl.tasksolver.common.util;

import org.springframework.util.MimeType;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class MimeDeserializer extends ValueDeserializer<MimeType>
{
	@Override
	public MimeType deserialize(final JsonParser p, final DeserializationContext ctxt) throws JacksonException
	{
		if (p == null || p.getString().isBlank())
		{
			return null;
		}

		return MimeType.valueOf(p.getString());

	}
}
