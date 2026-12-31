package net.minecraft.text;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.LowercaseEnumTypeAdapterFactory;

public interface Text extends Iterable<Text> {
    Text setStyle(Style style);

    Style getStyle();

    Text append(String text);

    Text append(Text text);

    String getContent();

    String buildString();

    String buildFormattedString();

    List<Text> getSiblings();

    Text copy();

    class Serializer implements JsonDeserializer<Text>, JsonSerializer<Text> {
        private static final Gson GSON;

        public Text deserialize(JsonElement element, Type type, JsonDeserializationContext ctx) throws JsonParseException {
            if (element.isJsonPrimitive()) {
                return new LiteralText(element.getAsString());
            }

            if (!element.isJsonObject()) {
                if (element.isJsonArray()) {
                    JsonArray jsonArray3 = element.getAsJsonArray();
                    Text text8 = null;

                    for (JsonElement jsonElement : jsonArray3) {
                        Text text9 = this.deserialize(jsonElement, jsonElement.getClass(), ctx);
                        if (text8 == null) {
                            text8 = text9;
                        } else {
                            text8.append(text9);
                        }
                    }

                    return text8;
                } else {
                    throw new JsonParseException("Don't know how to turn " + element.toString() + " into a Component");
                }
            } else {
                JsonObject jsonObject = element.getAsJsonObject();
                Text text;
                if (jsonObject.has("text")) {
                    text = new LiteralText(jsonObject.get("text").getAsString());
                } else if (jsonObject.has("translate")) {
                    String string = jsonObject.get("translate").getAsString();
                    if (jsonObject.has("with")) {
                        JsonArray jsonArray = jsonObject.getAsJsonArray("with");
                        Object[] objects = new Object[jsonArray.size()];

                        for (int i = 0; i < objects.length; i++) {
                            objects[i] = this.deserialize(jsonArray.get(i), type, ctx);
                            if (objects[i] instanceof LiteralText) {
                                LiteralText literalText = (LiteralText)objects[i];
                                if (literalText.getStyle().isEmpty() && literalText.getSiblings().isEmpty()) {
                                    objects[i] = literalText.getRawString();
                                }
                            }
                        }

                        text = new TranslatableText(string, objects);
                    } else {
                        text = new TranslatableText(string);
                    }
                } else if (jsonObject.has("score")) {
                    JsonObject jsonObject2 = jsonObject.getAsJsonObject("score");
                    if (!jsonObject2.has("name") || !jsonObject2.has("objective")) {
                        throw new JsonParseException("A score component needs a least a name and an objective");
                    }

                    text = new ScoreText(JsonUtils.getString(jsonObject2, "name"), JsonUtils.getString(jsonObject2, "objective"));
                    if (jsonObject2.has("value")) {
                        ((ScoreText)text).setValue(JsonUtils.getString(jsonObject2, "value"));
                    }
                } else {
                    if (!jsonObject.has("selector")) {
                        throw new JsonParseException("Don't know how to turn " + element.toString() + " into a Component");
                    }

                    text = new SelectorText(JsonUtils.getString(jsonObject, "selector"));
                }

                if (jsonObject.has("extra")) {
                    JsonArray jsonArray2 = jsonObject.getAsJsonArray("extra");
                    if (jsonArray2.size() <= 0) {
                        throw new JsonParseException("Unexpected empty array of components");
                    }

                    for (int j = 0; j < jsonArray2.size(); j++) {
                        text.append(this.deserialize(jsonArray2.get(j), type, ctx));
                    }
                }

                text.setStyle(ctx.deserialize(element, Style.class));
                return text;
            }
        }

        private void addStyle(Style style, JsonObject json, JsonSerializationContext context) {
            JsonElement jsonElement = context.serialize(style);
            if (jsonElement.isJsonObject()) {
                JsonObject jsonObject = (JsonObject)jsonElement;

                for (Entry<String, JsonElement> entry : jsonObject.entrySet()) {
                    json.add(entry.getKey(), entry.getValue());
                }
            }
        }

        public JsonElement serialize(Text value, Type type, JsonSerializationContext ctx) {
            if (value instanceof LiteralText && value.getStyle().isEmpty() && value.getSiblings().isEmpty()) {
                return new JsonPrimitive(((LiteralText)value).getRawString());
            }

            JsonObject jsonObject = new JsonObject();
            if (!value.getStyle().isEmpty()) {
                this.addStyle(value.getStyle(), jsonObject, ctx);
            }

            if (!value.getSiblings().isEmpty()) {
                JsonArray jsonArray = new JsonArray();

                for (Text text : value.getSiblings()) {
                    jsonArray.add(this.serialize(text, text.getClass(), ctx));
                }

                jsonObject.add("extra", jsonArray);
            }

            if (value instanceof LiteralText) {
                jsonObject.addProperty("text", ((LiteralText)value).getRawString());
            } else if (value instanceof TranslatableText) {
                TranslatableText translatableText = (TranslatableText)value;
                jsonObject.addProperty("translate", translatableText.getKey());
                if (translatableText.getArgs() != null && translatableText.getArgs().length > 0) {
                    JsonArray jsonArray2 = new JsonArray();

                    for (Object object : translatableText.getArgs()) {
                        if (object instanceof Text) {
                            jsonArray2.add(this.serialize((Text)object, object.getClass(), ctx));
                        } else {
                            jsonArray2.add(new JsonPrimitive(String.valueOf(object)));
                        }
                    }

                    jsonObject.add("with", jsonArray2);
                }
            } else if (value instanceof ScoreText) {
                ScoreText scoreText = (ScoreText)value;
                JsonObject jsonObject2 = new JsonObject();
                jsonObject2.addProperty("name", scoreText.getOwner());
                jsonObject2.addProperty("objective", scoreText.getObjective());
                jsonObject2.addProperty("value", scoreText.getContent());
                jsonObject.add("score", jsonObject2);
            } else {
                if (!(value instanceof SelectorText)) {
                    throw new IllegalArgumentException("Don't know how to serialize " + value + " as a Component");
                }

                SelectorText selectorText = (SelectorText)value;
                jsonObject.addProperty("selector", selectorText.getPattern());
            }

            return jsonObject;
        }

        public static String toJson(Text text) {
            return GSON.toJson(text);
        }

        public static Text fromJson(String s) {
            return GSON.fromJson(s, Text.class);
        }

        static {
            GsonBuilder gsonBuilder = new GsonBuilder();
            gsonBuilder.registerTypeHierarchyAdapter(Text.class, new Text.Serializer());
            gsonBuilder.registerTypeHierarchyAdapter(Style.class, new Style.Serializer());
            gsonBuilder.registerTypeAdapterFactory(new LowercaseEnumTypeAdapterFactory());
            GSON = gsonBuilder.create();
        }
    }
}
