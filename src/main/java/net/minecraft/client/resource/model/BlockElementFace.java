package net.minecraft.client.resource.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.math.Direction;

public class BlockElementFace {
    public static final Direction UNCULLED = null;
    public final Direction cullFace;
    public final int tintIndex;
    public final String texture;
    public final BlockElementTexture textureCoords;

    public BlockElementFace(Direction cullFace, int tintIndex, String texture, BlockElementTexture textureCoords) {
        this.cullFace = cullFace;
        this.tintIndex = tintIndex;
        this.texture = texture;
        this.textureCoords = textureCoords;
    }

    static class Serializer implements JsonDeserializer<BlockElementFace> {
        public BlockElementFace deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            Direction direction = this.deserializeCullFace(jsonObject);
            int i = this.deserializeTintIndex(jsonObject);
            String string = this.deserializeTexture(jsonObject);
            BlockElementTexture blockElementTexture = jsonDeserializationContext.deserialize(jsonObject, BlockElementTexture.class);
            return new BlockElementFace(direction, i, string, blockElementTexture);
        }

        protected int deserializeTintIndex(JsonObject json) {
            return JsonUtils.getIntegerOrDefault(json, "tintindex", -1);
        }

        private String deserializeTexture(JsonObject json) {
            return JsonUtils.getString(json, "texture");
        }

        private Direction deserializeCullFace(JsonObject json) {
            String string = JsonUtils.getStringOrDefault(json, "cullface", "");
            return Direction.byKey(string);
        }
    }
}
