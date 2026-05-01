import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import ru.luk.virtazs.log.ClientLogger;

import java.io.IOException;
import java.io.StringReader;
import java.util.Map;

public class JsonUtil {

    private static final Gson gson = new Gson();
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final String jsonParserErr = "[Json parser]: ERROR: ";

    public static <T> T jsonToPojo(String json, Class<T> cls) {
        try{
            return gson.fromJson(json, cls);
        }catch (JsonSyntaxException e){
            ClientLogger.log(jsonParserErr + "Couldn't parse json into class " + cls.getName() + "\n" + json);
        }
        return null;
    }

    public static String flattenJson(String json) {
        try{
            return mapper.writeValueAsString(
                    mapper.readTree(json)
            );
        }catch (Exception e){

            ClientLogger.log(jsonParserErr + e.getMessage());
        }
        return null;
    }

    public static String pojoToJson(Object obj) {
        return gson.toJson(obj);
    }

    private static void insertNewValue(JsonObject jsonObject, String key, Object newValue) {
        if (newValue == null) {
            jsonObject.addProperty(key, (String) null);
        } else if (newValue instanceof Number number) {
            jsonObject.addProperty(key, number);
        } else if (newValue instanceof Boolean b) {
            jsonObject.addProperty(key, b);
        } else if (newValue instanceof Character c) {
            jsonObject.addProperty(key, c);
        } else {
            jsonObject.addProperty(key, String.valueOf(newValue));
        }
    }

    public static String getFieldValue(String json, String targetKey) {
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            return findInValue(reader, targetKey);
        } catch (IOException e) {
            return null;
        }
    }

    private static String findInValue(JsonReader reader, String targetKey) throws IOException {
        JsonToken token = reader.peek();

        if (token == JsonToken.BEGIN_OBJECT) {
            reader.beginObject();
            while (reader.hasNext()) {
                String name = reader.nextName();
                if (name.equals(targetKey)) {
                    return readSimpleValue(reader);
                }
                String found = findInValue(reader, targetKey);
                if (found != null) {
                    return found;
                }
            }
            reader.endObject();

        } else if (token == JsonToken.BEGIN_ARRAY) {
            reader.beginArray();
            while (reader.hasNext()) {
                String found = findInValue(reader, targetKey);
                if (found != null) {
                    return found;
                }
            }
            reader.endArray();

        } else {
            reader.skipValue();
        }
        return null;
    }

    private static String readSimpleValue(JsonReader reader) throws IOException {
        JsonToken token = reader.peek();
        return switch (token) {
            case STRING -> reader.nextString();
            case NUMBER -> reader.nextString();
            case BOOLEAN -> Boolean.toString(reader.nextBoolean());
            case NULL -> {
                reader.nextNull();
                yield null;
            }
            default -> {
                reader.skipValue();
                yield null;
            }
        };
    }

    public static String replaceValue(String json, String key, Object newValue) {
        try {
            JsonNode root = mapper.readTree(json);
            replaceValueInNode(root, key, newValue);
            return mapper.writeValueAsString(root);
        } catch (Exception e) {
            return json;
        }
    }

    private static void replaceValueInNode(JsonNode node, String key, Object newValue) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            if (obj.has(key)) {
                if (newValue instanceof Number) {
                    obj.put(key, ((Number) newValue).longValue());
                } else if (newValue instanceof Boolean) {
                    obj.put(key, (Boolean) newValue);
                } else {
                    obj.put(key, String.valueOf(newValue));
                }
            }
            obj.fields().forEachRemaining(entry -> replaceValueInNode(entry.getValue(), key, newValue));
        } else if (node.isArray()) {
            node.forEach(item -> replaceValueInNode(item, key, newValue));
        }
    }
}
