package net.minecraft.client.resource.metadata.serializer;

import com.google.common.collect.Lists;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.util.List;
import net.minecraft.client.resource.metadata.AnimationFrame;
import net.minecraft.client.resource.metadata.AnimationMetadata;
import net.minecraft.util.JsonUtils;
import org.apache.commons.lang3.Validate;

public class AnimationMetadataSerializer extends AbstractResourceMetadataSerializer<AnimationMetadata> implements JsonSerializer<AnimationMetadata> {
    public AnimationMetadata deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        List<AnimationFrame> list = Lists.newArrayList();
        JsonObject jsonObject = JsonUtils.asJsonObject(json, "metadata section");
        int i = JsonUtils.getIntegerOrDefault(jsonObject, "frametime", 1);
        if (i != 1) {
            Validate.inclusiveBetween(1L, 2147483647L, i, "Invalid default frame time");
        }

        if (jsonObject.has("frames")) {
            try {
                JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "frames");

                for (int j = 0; j < jsonArray.size(); j++) {
                    JsonElement jsonElement = jsonArray.get(j);
                    AnimationFrame animationFrame = this.deserializeFrame(j, jsonElement);
                    if (animationFrame != null) {
                        list.add(animationFrame);
                    }
                }
            } catch (ClassCastException classCastException) {
                throw new JsonParseException("Invalid animation->frames: expected array, was " + jsonObject.get("frames"), classCastException);
            }
        }

        int k = JsonUtils.getIntegerOrDefault(jsonObject, "width", -1);
        int l = JsonUtils.getIntegerOrDefault(jsonObject, "height", -1);
        if (k != -1) {
            Validate.inclusiveBetween(1L, 2147483647L, k, "Invalid width");
        }

        if (l != -1) {
            Validate.inclusiveBetween(1L, 2147483647L, l, "Invalid height");
        }

        boolean bl = JsonUtils.getBooleanOrDefault(jsonObject, "interpolate", false);
        return new AnimationMetadata(list, k, l, i, bl);
    }

    private AnimationFrame deserializeFrame(int index, JsonElement json) {
        if (json.isJsonPrimitive()) {
            return new AnimationFrame(JsonUtils.asInteger(json, "frames[" + index + "]"));
        }

        if (json.isJsonObject()) {
            JsonObject jsonObject = JsonUtils.asJsonObject(json, "frames[" + index + "]");
            int i = JsonUtils.getIntegerOrDefault(jsonObject, "time", -1);
            if (jsonObject.has("time")) {
                Validate.inclusiveBetween(1L, 2147483647L, i, "Invalid frame time");
            }

            int j = JsonUtils.getInteger(jsonObject, "index");
            Validate.inclusiveBetween(0L, 2147483647L, j, "Invalid frame index");
            return new AnimationFrame(j, i);
        } else {
            return null;
        }
    }

    public JsonElement serialize(AnimationMetadata metadata, Type type, JsonSerializationContext context) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("frametime", metadata.getDefaultFrameTime());
        if (metadata.getFrameWidth() != -1) {
            jsonObject.addProperty("width", metadata.getFrameWidth());
        }

        if (metadata.getFrameHeight() != -1) {
            jsonObject.addProperty("height", metadata.getFrameHeight());
        }

        if (metadata.getFrameCount() > 0) {
            JsonArray jsonArray = new JsonArray();

            for (int i = 0; i < metadata.getFrameCount(); i++) {
                if (metadata.hasFrameTime(i)) {
                    JsonObject jsonObject2 = new JsonObject();
                    jsonObject2.addProperty("index", metadata.getFrameIndex(i));
                    jsonObject2.addProperty("time", metadata.getFrameTime(i));
                    jsonArray.add(jsonObject2);
                } else {
                    jsonArray.add(new JsonPrimitive(metadata.getFrameIndex(i)));
                }
            }

            jsonObject.add("frames", jsonArray);
        }

        return jsonObject;
    }

    @Override
    public String getName() {
        return "animation";
    }
}
