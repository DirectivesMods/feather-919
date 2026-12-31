package net.minecraft.client.resource.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.client.render.platform.GlStateManager;

public class ModelTransformations {
    public static final ModelTransformations NONE = new ModelTransformations();
    public static float translateX = 0.0F;
    public static float translateY = 0.0F;
    public static float translateZ = 0.0F;
    public static float rotateX = 0.0F;
    public static float rotateY = 0.0F;
    public static float rotateZ = 0.0F;
    public static float scaleX = 0.0F;
    public static float scaleY = 0.0F;
    public static float scaleZ = 0.0F;
    public final ModelTransformation thirdPerson;
    public final ModelTransformation firstPerson;
    public final ModelTransformation head;
    public final ModelTransformation gui;
    public final ModelTransformation ground;
    public final ModelTransformation fixed;

    private ModelTransformations() {
        this(
            ModelTransformation.NONE,
            ModelTransformation.NONE,
            ModelTransformation.NONE,
            ModelTransformation.NONE,
            ModelTransformation.NONE,
            ModelTransformation.NONE
        );
    }

    public ModelTransformations(ModelTransformations transformations) {
        this.thirdPerson = transformations.thirdPerson;
        this.firstPerson = transformations.firstPerson;
        this.head = transformations.head;
        this.gui = transformations.gui;
        this.ground = transformations.ground;
        this.fixed = transformations.fixed;
    }

    public ModelTransformations(
        ModelTransformation thirdPerson,
        ModelTransformation firstPerson,
        ModelTransformation head,
        ModelTransformation gui,
        ModelTransformation ground,
        ModelTransformation fixed
    ) {
        this.thirdPerson = thirdPerson;
        this.firstPerson = firstPerson;
        this.head = head;
        this.gui = gui;
        this.ground = ground;
        this.fixed = fixed;
    }

    public void apply(ModelTransformations.Type type) {
        ModelTransformation modelTransformation = this.get(type);
        if (modelTransformation != ModelTransformation.NONE) {
            GlStateManager.translatef(
                modelTransformation.translation.x + translateX, modelTransformation.translation.y + translateY, modelTransformation.translation.z + translateZ
            );
            GlStateManager.rotatef(modelTransformation.rotation.y + rotateY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotatef(modelTransformation.rotation.x + rotateX, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotatef(modelTransformation.rotation.z + rotateZ, 0.0F, 0.0F, 1.0F);
            GlStateManager.scalef(modelTransformation.scale.x + scaleX, modelTransformation.scale.y + scaleY, modelTransformation.scale.z + scaleZ);
        }
    }

    public ModelTransformation get(ModelTransformations.Type type) {
        switch (type) {
            case THIRD_PERSON:
                return this.thirdPerson;
            case FIRST_PERSON:
                return this.firstPerson;
            case HEAD:
                return this.head;
            case GUI:
                return this.gui;
            case GROUND:
                return this.ground;
            case FIXED:
                return this.fixed;
            default:
                return ModelTransformation.NONE;
        }
    }

    public boolean has(ModelTransformations.Type type) {
        return !this.get(type).equals(ModelTransformation.NONE);
    }

    static class Serializer implements JsonDeserializer<ModelTransformations> {
        public ModelTransformations deserialize(JsonElement element, java.lang.reflect.Type type, JsonDeserializationContext ctx) throws JsonParseException {
            JsonObject jsonObject = element.getAsJsonObject();
            ModelTransformation modelTransformation = this.deserializeItemTransform(ctx, jsonObject, "thirdperson");
            ModelTransformation modelTransformation2 = this.deserializeItemTransform(ctx, jsonObject, "firstperson");
            ModelTransformation modelTransformation3 = this.deserializeItemTransform(ctx, jsonObject, "head");
            ModelTransformation modelTransformation4 = this.deserializeItemTransform(ctx, jsonObject, "gui");
            ModelTransformation modelTransformation5 = this.deserializeItemTransform(ctx, jsonObject, "ground");
            ModelTransformation modelTransformation6 = this.deserializeItemTransform(ctx, jsonObject, "fixed");
            return new ModelTransformations(
                modelTransformation, modelTransformation2, modelTransformation3, modelTransformation4, modelTransformation5, modelTransformation6
            );
        }

        private ModelTransformation deserializeItemTransform(JsonDeserializationContext context, JsonObject json, String key) {
            return json.has(key) ? context.deserialize(json.get(key), ModelTransformation.class) : ModelTransformation.NONE;
        }
    }

    public enum Type {
        NONE,
        THIRD_PERSON,
        FIRST_PERSON,
        HEAD,
        GUI,
        GROUND,
        FIXED;
    }
}
