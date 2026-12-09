package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.MathHelper;
import java.util.*;

/** Compiled surface rule tree. Shared world's envelope is supplied by Core. */
final class OthersideSurface {
    private interface Rule { IBlockState apply(Context c); }
    private interface Condition { boolean test(Context c); }
    static final class Context {
        int x,y,z,depth,surfaceDepth;String biome;OthersideNoise noise;
    }
    private final Rule rule=compile(OthersideNoise.SETTINGS.getAsJsonObject("surface_rule"));
    IBlockState apply(Context c){return rule.apply(c);}
    private static Rule compile(JsonObject definition){
        switch(definition.get("type").getAsString()){
            case "minecraft:block":
                JsonObject encoded=definition.getAsJsonObject("result_state");IBlockState s=ModernRegistry.state(encoded.get("Name").getAsString());
                if(encoded.has("Properties"))for(Map.Entry<String,JsonElement> p:encoded.getAsJsonObject("Properties").entrySet())s=LegacyBlocks.Stateful.with(s,p.getKey(),p.getValue().getAsString());
                final IBlockState state=s;
                return c->state;
            case "minecraft:sequence":
                List<Rule> children=new ArrayList<>();for(JsonElement child:definition.getAsJsonArray("sequence"))children.add(compile(child.getAsJsonObject()));
                return c->{for(Rule child:children){IBlockState result=child.apply(c);if(result!=null)return result;}return null;};
            case "minecraft:condition":
                JsonObject test=definition.getAsJsonObject("if_true");
                // Do not introduce a second roof inside the mixed surface/cave world.
                // Core enforces the requested Y=128/65 bedrock only in cave-only mode.
                if(test.toString().contains("minecraft:bedrock_floor")||test.toString().contains("minecraft:bedrock_roof"))return c->null;
                Condition condition=condition(test);Rule child=compile(definition.getAsJsonObject("then_run"));return c->condition.test(c)?child.apply(c):null;
            default:throw new IllegalStateException("Unsupported Otherside surface rule "+definition);
        }
    }
    private static Condition condition(JsonObject d){
        switch(d.get("type").getAsString()){
            case "minecraft:biome":Set<String> biomes=new HashSet<>();for(JsonElement b:d.getAsJsonArray("biome_is"))biomes.add(b.getAsString());return c->biomes.contains(c.biome);
            case "minecraft:not":Condition child=condition(d.getAsJsonObject("invert"));return c->!child.test(c);
            case "minecraft:stone_depth":
                if(!d.get("surface_type").getAsString().equals("floor"))throw new IllegalStateException("Unmapped ceiling rule");
                int offset=d.get("offset").getAsInt();boolean add=d.get("add_surface_depth").getAsBoolean();return c->c.depth<=1+offset+(add?c.surfaceDepth:0);
            case "minecraft:vertical_gradient":
                int low=anchor(d.getAsJsonObject("true_at_and_below")),high=anchor(d.getAsJsonObject("false_at_and_above"));String salt=d.get("random_name").getAsString();
                return c->c.y<=low||c.y<high&&c.noise.random(salt,c.x,c.y,c.z)<(high-c.y)/(float)(high-low);
            default:throw new IllegalStateException("Unsupported Otherside surface condition "+d);
        }
    }
    private static int anchor(JsonObject a){if(a.has("above_bottom"))return a.get("above_bottom").getAsInt()-64;if(a.has("below_top"))return 63-a.get("below_top").getAsInt();return a.get("absolute").getAsInt()-64;}
}
