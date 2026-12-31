package net.minecraft.client.resource.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.util.vector.Vector3f;

public class ModelTransformation {
    public static final ModelTransformation NONE = new ModelTransformation(new Vector3f(), new Vector3f(), new Vector3f(1.0F, 1.0F, 1.0F));
    public final Vector3f rotation;
    public final Vector3f translation;
    public final Vector3f scale;

    public ModelTransformation(Vector3f rotation, Vector3f translation, Vector3f scale) {
        this.rotation = new Vector3f(rotation);
        this.translation = new Vector3f(translation);
        this.scale = new Vector3f(scale);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        } else if (this.getClass() != object.getClass()) {
            return false;
        } else {
            ModelTransformation modelTransformation = (ModelTransformation)object;
            if (!this.rotation.equals(modelTransformation.rotation)) {
                return false;
            } else {
                return !this.scale.equals(modelTransformation.scale) ? false : this.translation.equals(modelTransformation.translation);
            }
        }
    }

    @Override
    public int hashCode() {
        int i = this.rotation.hashCode();
        i = 31 * i + this.translation.hashCode();
        return 31 * i + this.scale.hashCode();
    }

    static class Serializer implements JsonDeserializer<ModelTransformation> {
        private static final Vector3f DEFAULT_ROTATION = new Vector3f(0.0F, 0.0F, 0.0F);
        private static final Vector3f DEFAULT_TRANSLATION = new Vector3f(0.0F, 0.0F, 0.0F);
        private static final Vector3f DEFAULT_SCALE = new Vector3f(1.0F, 1.0F, 1.0F);

        public ModelTransformation deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            Vector3f vector3f = this.deserializeVector3f(jsonObject, "rotation", DEFAULT_ROTATION);
            Vector3f vector3f2 = this.deserializeVector3f(jsonObject, "translation", DEFAULT_TRANSLATION);
            vector3f2.scale(0.0625F);
            vector3f2.x = MathHelper.clamp(vector3f2.x, -1.5F, 1.5F);
            vector3f2.y = MathHelper.clamp(vector3f2.y, -1.5F, 1.5F);
            vector3f2.z = MathHelper.clamp(vector3f2.z, -1.5F, 1.5F);
            Vector3f vector3f3 = this.deserializeVector3f(jsonObject, "scale", DEFAULT_SCALE);
            vector3f3.x = MathHelper.clamp(vector3f3.x, -4.0F, 4.0F);
            vector3f3.y = MathHelper.clamp(vector3f3.y, -4.0F, 4.0F);
            vector3f3.z = MathHelper.clamp(vector3f3.z, -4.0F, 4.0F);
            return new ModelTransformation(vector3f, vector3f2, vector3f3);
        }

        private Vector3f deserializeVector3f(JsonObject json, String key, Vector3f defaultValue) {
            if (!json.has(key)) {
                return defaultValue;
            }

            JsonArray jsonArray = JsonUtils.getJsonArray(json, key);
            if (jsonArray.size() != 3) {
                throw new JsonParseException("Expected 3 " + key + " values, found: " + jsonArray.size());
            }

            float[] fs = new float[3];

            for (int i = 0; i < fs.length; i++) {
                fs[i] = JsonUtils.asFloat(jsonArray.get(i), key + "[" + i + "]");
            }

            return new Vector3f(fs[0], fs[1], fs[2]);
        }
    }
}
