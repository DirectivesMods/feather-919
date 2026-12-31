package net.minecraft.client.resource.model;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.Reader;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resource.Identifier;
import net.minecraft.util.JsonUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class BlockModel {
    private static final Logger LOGGER = LogManager.getLogger();
    static final Gson GSON = new GsonBuilder()
        .registerTypeAdapter(BlockModel.class, new BlockModel.Serializer())
        .registerTypeAdapter(BlockElement.class, new BlockElement.Serializer())
        .registerTypeAdapter(BlockElementFace.class, new BlockElementFace.Serializer())
        .registerTypeAdapter(BlockElementTexture.class, new BlockElementTexture.Serializer())
        .registerTypeAdapter(ModelTransformation.class, new ModelTransformation.Serializer())
        .registerTypeAdapter(ModelTransformations.class, new ModelTransformations.Serializer())
        .create();
    private final List<BlockElement> elements;
    private final boolean gui3d;
    private final boolean ambientOcclusion;
    private ModelTransformations transformations;
    public String name = "";
    protected final Map<String, String> textures;
    protected BlockModel parent;
    protected Identifier parentLocation;

    public static BlockModel fromJson(Reader reader) {
        return GSON.fromJson(reader, BlockModel.class);
    }

    public static BlockModel fromJson(String s) {
        return fromJson(new StringReader(s));
    }

    public BlockModel(List<BlockElement> elements, Map<String, String> textures, boolean ambientOcclusion, boolean gui3d, ModelTransformations transformations) {
        this(null, elements, textures, ambientOcclusion, gui3d, transformations);
    }

    protected BlockModel(Identifier parentLocation, Map<String, String> textures, boolean ambientOcclusion, boolean gui3d, ModelTransformations transformations) {
        this(parentLocation, Collections.emptyList(), textures, ambientOcclusion, gui3d, transformations);
    }

    private BlockModel(
        Identifier parentLocation,
        List<BlockElement> elements,
        Map<String, String> textures,
        boolean ambientOcclusion,
        boolean gui3d,
        ModelTransformations transformations
    ) {
        this.elements = elements;
        this.ambientOcclusion = ambientOcclusion;
        this.gui3d = gui3d;
        this.textures = textures;
        this.parentLocation = parentLocation;
        this.transformations = transformations;
    }

    public List<BlockElement> getElements() {
        return this.hasParent() ? this.parent.getElements() : this.elements;
    }

    private boolean hasParent() {
        return this.parent != null;
    }

    public boolean usesAmbientOcclusion() {
        return this.hasParent() ? this.parent.usesAmbientOcclusion() : this.ambientOcclusion;
    }

    public boolean isGui3d() {
        return this.gui3d;
    }

    public boolean isComplete() {
        return this.parentLocation == null || this.parent != null && this.parent.isComplete();
    }

    public void findParent(Map<Identifier, BlockModel> models) {
        if (this.parentLocation != null) {
            this.parent = models.get(this.parentLocation);
        }
    }

    public boolean hasTexture(String path) {
        return !"missingno".equals(this.getTexture(path));
    }

    public String getTexture(String path) {
        if (!this.isTextureReference(path)) {
            path = '#' + path;
        }

        return this.getTexture(path, new BlockModel.TextureContext(this));
    }

    private String getTexture(String path, BlockModel.TextureContext context) {
        if (this.isTextureReference(path)) {
            if (this == context.current) {
                LOGGER.warn("Unable to resolve texture due to upward reference: " + path + " in " + this.name);
                return "missingno";
            }

            String string = this.textures.get(path.substring(1));
            if (string == null && this.hasParent()) {
                string = this.parent.getTexture(path, context);
            }

            context.current = this;
            if (string != null && this.isTextureReference(string)) {
                string = context.root.getTexture(string, context);
            }

            return string != null && !this.isTextureReference(string) ? string : "missingno";
        } else {
            return path;
        }
    }

    private boolean isTextureReference(String path) {
        return path.charAt(0) == '#';
    }

    public Identifier getParentLocation() {
        return this.parentLocation;
    }

    public BlockModel getRoot() {
        return this.hasParent() ? this.parent.getRoot() : this;
    }

    public ModelTransformations getTransformations() {
        ModelTransformation modelTransformation = this.getTransformation(ModelTransformations.Type.THIRD_PERSON);
        ModelTransformation modelTransformation2 = this.getTransformation(ModelTransformations.Type.FIRST_PERSON);
        ModelTransformation modelTransformation3 = this.getTransformation(ModelTransformations.Type.HEAD);
        ModelTransformation modelTransformation4 = this.getTransformation(ModelTransformations.Type.GUI);
        ModelTransformation modelTransformation5 = this.getTransformation(ModelTransformations.Type.GROUND);
        ModelTransformation modelTransformation6 = this.getTransformation(ModelTransformations.Type.FIXED);
        return new ModelTransformations(
            modelTransformation, modelTransformation2, modelTransformation3, modelTransformation4, modelTransformation5, modelTransformation6
        );
    }

    private ModelTransformation getTransformation(ModelTransformations.Type type) {
        return this.parent != null && !this.transformations.has(type) ? this.parent.getTransformation(type) : this.transformations.get(type);
    }

    public static void checkHierarchy(Map<Identifier, BlockModel> models) {
        for (BlockModel blockModel : models.values()) {
            try {
                BlockModel blockModel2 = blockModel.parent;

                for (BlockModel blockModel3 = blockModel2.parent; blockModel2 != blockModel3; blockModel3 = blockModel3.parent.parent) {
                    blockModel2 = blockModel2.parent;
                }

                throw new BlockModel.InvalidHierarchyException();
            } catch (NullPointerException var5) {
            }
        }
    }

    public static class InvalidHierarchyException extends RuntimeException {
    }

    public static class Serializer implements JsonDeserializer<BlockModel> {
        public BlockModel deserialize(JsonElement jsonElement, Type type, JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            List<BlockElement> list = this.deserializeElements(jsonDeserializationContext, jsonObject);
            String string = this.getParentName(jsonObject);
            boolean bl = StringUtils.isEmpty(string);
            boolean bl2 = list.isEmpty();
            if (bl2 && bl) {
                throw new JsonParseException("BlockModel requires either elements or parent, found neither");
            }

            if (!bl && !bl2) {
                throw new JsonParseException("BlockModel requires either elements or parent, found both");
            }

            Map<String, String> map = this.deserializeTextures(jsonObject);
            boolean bl3 = this.getAmbientOcclusion(jsonObject);
            ModelTransformations modelTransformations = ModelTransformations.NONE;
            if (jsonObject.has("display")) {
                JsonObject jsonObject2 = JsonUtils.getJsonObject(jsonObject, "display");
                modelTransformations = jsonDeserializationContext.deserialize(jsonObject2, ModelTransformations.class);
            }

            return bl2
                ? new BlockModel(new Identifier(string), map, bl3, true, modelTransformations)
                : new BlockModel(list, map, bl3, true, modelTransformations);
        }

        private Map<String, String> deserializeTextures(JsonObject json) {
            Map<String, String> map = Maps.newHashMap();
            if (json.has("textures")) {
                JsonObject jsonObject = json.getAsJsonObject("textures");

                for (Entry<String, JsonElement> entry : jsonObject.entrySet()) {
                    map.put(entry.getKey(), entry.getValue().getAsString());
                }
            }

            return map;
        }

        private String getParentName(JsonObject json) {
            return JsonUtils.getStringOrDefault(json, "parent", "");
        }

        protected boolean getAmbientOcclusion(JsonObject json) {
            return JsonUtils.getBooleanOrDefault(json, "ambientocclusion", true);
        }

        protected List<BlockElement> deserializeElements(JsonDeserializationContext context, JsonObject json) {
            List<BlockElement> list = Lists.newArrayList();
            if (json.has("elements")) {
                for (JsonElement jsonElement : JsonUtils.getJsonArray(json, "elements")) {
                    list.add(context.deserialize(jsonElement, BlockElement.class));
                }
            }

            return list;
        }
    }

    static final class TextureContext {
        public final BlockModel root;
        public BlockModel current;

        private TextureContext(BlockModel root) {
            this.root = root;
        }
    }
}
