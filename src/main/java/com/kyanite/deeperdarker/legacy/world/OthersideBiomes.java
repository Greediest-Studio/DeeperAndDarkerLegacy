package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.util.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import com.kyanite.deeperdarker.legacy.content.*;
import sculk.core.api.SculkWorldgenRegistry;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class OthersideBiomes {
    public static final Map<String,CaveBiome> BIOMES=new LinkedHashMap<>();
    private static final ResourceLocation OWNER=Content.id("otherside");
    @SubscribeEvent public static void register(RegistryEvent.Register<Biome> event){
        for(Map.Entry<String,JsonElement> entry:SourceData.DATA.entrySet())if(entry.getKey().startsWith("deeperdarker/worldgen/biome/")){
            String name=entry.getKey().substring("deeperdarker/worldgen/biome/".length()).replace(".json","");
            CaveBiome biome=new CaveBiome(name,entry.getValue().getAsJsonObject());event.getRegistry().register(biome);BIOMES.put(name,biome);
        }
    }
    public static void init(){
        BIOMES.values().forEach(CaveBiome::populateSpawns);
        JsonArray entries=SourceData.DATA.getAsJsonObject("deeperdarker/dimension/otherside.json").getAsJsonObject("generator").getAsJsonObject("biome_source").getAsJsonArray("biomes");
        for(JsonElement e:entries){JsonObject d=e.getAsJsonObject();CaveBiome biome=BIOMES.get(new ResourceLocation(d.get("biome").getAsString()).getPath());
            SculkWorldgenRegistry.registerBiome(OWNER,biome,d.getAsJsonObject("parameters"),SculkWorldgenRegistry.Layer.UNDERGROUND);
        }
        SculkWorldgenRegistry.register(OWNER,OthersideTerrain::new);
    }
    public static final class CaveBiome extends Biome {
        public final JsonObject source;
        CaveBiome(String name,JsonObject d){
            super(new BiomeProperties(display(name)).setTemperature(d.get("temperature").getAsFloat()).setRainfall(d.get("downfall").getAsFloat()).setRainDisabled().setWaterColor(d.getAsJsonObject("effects").get("water_color").getAsInt()));
            setRegistryName(Content.id(name));source=d;
            spawnableMonsterList.clear();spawnableCreatureList.clear();spawnableWaterCreatureList.clear();spawnableCaveCreatureList.clear();
        }
        @Override public void decorate(net.minecraft.world.World world,Random random,net.minecraft.util.math.BlockPos pos){ }
        private void populateSpawns(){
            for(Map.Entry<String,JsonElement> category:source.getAsJsonObject("spawners").entrySet()){
                net.minecraft.entity.EnumCreatureType type=category.getKey().equals("monster")?net.minecraft.entity.EnumCreatureType.MONSTER:
                        category.getKey().equals("creature")?net.minecraft.entity.EnumCreatureType.CREATURE:
                        category.getKey().equals("ambient")?net.minecraft.entity.EnumCreatureType.AMBIENT:net.minecraft.entity.EnumCreatureType.WATER_CREATURE;
                for(JsonElement value:category.getValue().getAsJsonArray()){
                    JsonObject entry=value.getAsJsonObject();ResourceLocation id=new ResourceLocation(entry.get("type").getAsString());
                    Class<? extends net.minecraft.entity.Entity> entity=net.minecraft.entity.EntityList.getClass(id);
                    if(entity==null&&id.getNamespace().equals("minecraft"))entity=net.minecraft.entity.EntityList.getClass(new ResourceLocation("farmers_future_delight",id.getPath()));
                    if(entity!=null&&net.minecraft.entity.EntityLiving.class.isAssignableFrom(entity))getSpawnableList(type).add(new SpawnListEntry(entity.asSubclass(net.minecraft.entity.EntityLiving.class),entry.get("weight").getAsInt(),entry.get("minCount").getAsInt(),entry.get("maxCount").getAsInt()));
                    else org.apache.logging.log4j.LogManager.getLogger("Deeper And Darker Legacy").warn("Unavailable biome spawn {} in {}",id,getRegistryName());
                }
            }
        }
        private static String display(String name){StringBuilder s=new StringBuilder();for(String word:name.split("_")){if(s.length()>0)s.append(' ');s.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));}return s.toString();}
    }
}
