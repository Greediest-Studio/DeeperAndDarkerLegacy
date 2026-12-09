package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class SourceData {
    public static final JsonObject CONTENT=read("content.json");
    public static final JsonObject DATA=read("data.json");
    private SourceData() { }
    public static JsonObject read(String file) {
        try(InputStream input=SourceData.class.getResourceAsStream("/assets/deeperdarker/legacy/"+file)) {
            if(input==null) throw new IllegalStateException("Missing upstream manifest "+file);
            return new JsonParser().parse(new InputStreamReader(input,StandardCharsets.UTF_8)).getAsJsonObject();
        } catch(IOException failure) { throw new IllegalStateException(file,failure); }
    }
    public static String text(JsonObject o,String key,String fallback) { return o.has(key)?o.get(key).getAsString():fallback; }
    public static int integer(JsonObject o,String key,int fallback) { return o.has(key)?o.get(key).getAsInt():fallback; }
    public static float number(JsonObject o,String key,float fallback) { return o.has(key)?o.get(key).getAsFloat():fallback; }
    public static boolean flag(JsonObject o,String key) { return o.has(key)&&o.get(key).getAsBoolean(); }
}
