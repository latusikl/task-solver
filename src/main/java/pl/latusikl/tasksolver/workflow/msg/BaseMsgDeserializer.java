package pl.latusikl.tasksolver.workflow.msg;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

public class BaseMsgDeserializer extends ValueDeserializer<BaseMsg>
{

	private static final String CONTENT_NODE = "content";

	@Override
	public BaseMsg deserialize(final JsonParser parser, final DeserializationContext deserializationContext)
	{
		final JsonNode node = deserializationContext.readTree(parser);
		final JsonNode content = node.get(CONTENT_NODE);
		final Class<? extends BaseMsg> target = (content != null && content.isArray()) ? TypedMsg.class : StandardMsg.class;
		return deserializationContext.readTreeAsValue(node, target);
	}
}
