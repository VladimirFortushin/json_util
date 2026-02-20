package ru.luk.smplogviewer.util;


import com.fasterxml.jackson.core.json.JsonWriteFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;


import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JsonUtil {

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .setPropertyNamingStrategy(PropertyNamingStrategies.LOWER_CAMEL_CASE)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(JsonWriteFeature.ESCAPE_NON_ASCII.mappedFeature(), false);

    private static final Gson prettyGson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .serializeNulls()
            .setPrettyPrinting()
            .create();

    private static final Gson gson = new Gson();

    public static String getFieldValue(String json, String key) {
        JsonElement element = JsonParser.parseString(json);
        return findValue(element, key);
    }

    public static String getFieldValueLanient(String json, String key) {
        JsonElement element = JsonParser.parseString(json);
        JsonObject obj = element.getAsJsonObject();

        if (obj.has(key)) {
            JsonElement value = obj.get(key);

            if (value.isJsonObject() || value.isJsonArray()) {
                return value.toString();
            } else if(value.isJsonNull()) {
                return null;
            }else{
                return value.getAsString();
            }
        }
        return null;
    }

    public static String pojoToJsonPretty(Object obj) {
        return prettyGson.toJson(obj);
    }

    public static String jsonToJsonPretty(String uglyJson) {
        return prettyGson.toJson(JsonParser.parseString(uglyJson));
    }

    public static <T> T jsonToPojoJackson(String json, Class<T> cls) {
        try {
            return objectMapper.readValue(json, cls);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static <T> T jsonToPojo(String json, Class<T> cls) {
        try{
            return gson.fromJson(json, cls);
        }catch (JsonSyntaxException e){
            ClientLogger.log("Couldn't parse json into class " + cls.getName() + "\n" + json);
        }
        return null;
    }

    public static String pojoToJson(Object obj) {
        return gson.toJson(obj);
    }


    public static String replaceValues(String json, Map<String, Object> keyValue) {
        JsonElement element = JsonParser.parseString(json);
        keyValue.forEach((key, value) -> updateValue(element, key, value));
        return element.toString();
    }

    public static String replaceValue(String json, String key, Object newValue) {
        JsonElement element = JsonParser.parseString(json);
        updateValue(element, key, newValue);
        return element.toString();
    }

    private static void updateValue(JsonElement element, String key, Object newValue) {
        if (element.isJsonObject()) {
            JsonObject jsonObject = element.getAsJsonObject();
            if (jsonObject.has(key)) {
                insertNewValue(jsonObject, key, newValue);
            }

            JsonObject myJsonObject = gson.fromJson(jsonObject, JsonObject.class);
            for (Map.Entry<String, JsonElement> entry : myJsonObject.entrySet()) {
                updateValue(entry.getValue(), key, newValue);
            }

        } else if (element.isJsonArray()) {
            for (JsonElement arrayElement : element.getAsJsonArray()) {
                updateValue(arrayElement, key, newValue);
            }
        }
    }

    public static String getJsonArray(String source, String key) {
        JsonObject jsonObject = JsonParser.parseString(source).getAsJsonObject();

        JsonArray newArray = null;
        try{
            newArray = jsonObject.get(key).getAsJsonArray();

        }catch (NullPointerException e){
            return jsonObject.get(key).toString();
        }
        return newArray.toString();
    }

    private static void insertNewValue(JsonObject jsonObject, String key, Object newValue) {
        if (newValue instanceof String) {
            jsonObject.addProperty(key, (String) newValue);
        } else if (newValue instanceof Number) {
            jsonObject.addProperty(key, (Number) newValue);
        } else if (newValue instanceof Boolean) {
            jsonObject.addProperty(key, (Boolean) newValue);
        } else if (newValue == null) {
            jsonObject.add(key, JsonNull.INSTANCE);
        } else if (newValue instanceof JsonArray) {
            jsonObject.add(key, (JsonArray) newValue);
        }
    }

    private static String findValue(JsonElement element, String key) {
        String result = null;
        if (element.isJsonObject()) {
            JsonObject jsonObject = element.getAsJsonObject();
            if (jsonObject.has(key)) {
                result = jsonObject.get(key).toString().replace("\"", "");
            }

            for (String innerKey : jsonObject.keySet()) {
                String innerResult = findValue(jsonObject.get(innerKey), key);
                if (innerResult != null) {
                    return innerResult;
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement arrayElement : element.getAsJsonArray()) {
                String arrayResult = findValue(arrayElement, key);
                if (arrayResult != null) {
                    return arrayResult;
                }
            }
        }
        return result;
    }

    private static boolean isArray(String orderFin) {
        try (JsonReader jsonReader = new JsonReader(new StringReader(orderFin))) {
            jsonReader.setLenient(true);
            JsonToken jsonToken = jsonReader.peek();

            return jsonToken == JsonToken.BEGIN_ARRAY || jsonToken == JsonToken.BEGIN_OBJECT;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
