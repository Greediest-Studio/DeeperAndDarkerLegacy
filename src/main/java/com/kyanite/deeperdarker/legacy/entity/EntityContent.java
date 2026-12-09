package com.kyanite.deeperdarker.legacy.entity;

import com.google.gson.*;
import java.util.*;
import com.kyanite.deeperdarker.legacy.DeeperDarkerLegacy;
import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.registry.EntityRegistry;

public final class EntityContent {
    public static final Map<String,Class<? extends Entity>> TYPES=new LinkedHashMap<>();
    private EntityContent(){}
    public static void init(){
        TYPES.put("sculk_leech",SculkLeech.class);TYPES.put("sculk_centipede",SculkCentipede.class);
        TYPES.put("sculk_snapper",SculkSnapper.class);TYPES.put("sludge",Sludge.class);TYPES.put("bubblox",Bubblox.class);
        TYPES.put("angler_fish",AnglerFish.class);TYPES.put("pot",OvercastPot.class);TYPES.put("potty",OvercastPot.Potty.class);TYPES.put("potter",OvercastPot.Potter.class);TYPES.put("shattered",Shattered.class);
        TYPES.put("acid_sprite",AcidSprite.class);
        TYPES.put("stalker",Stalker.class);TYPES.put("shriek_worm",ShriekWorm.class);TYPES.put("overcaster",Overcaster.class);
        TYPES.put("floater",Floater.class);TYPES.put("sculk_millipede",SculkMillipede.class);TYPES.put("overseer_crystal_projectile",CrystalProjectile.class);
        TYPES.put("blooming_golem",BloomingGolem.class);
        TYPES.put("overcast_vessel",OvercastVessel.class);TYPES.put("overcast_vessel_item",OvercastVesselItem.class);
        TYPES.put("overseer",Overseer.class);TYPES.put("overseer_crystal",OverseerCrystal.class);TYPES.put("overseer_laser",OverseerLaser.class);
        TYPES.put("boat",DadBoat.class);TYPES.put("chest_boat",DadChestBoat.class);TYPES.put("icicle_shard",IcicleShard.class);
        int numeric=0;
        for(JsonElement value:SourceData.CONTENT.getAsJsonArray("entities")){
            String name=value.getAsJsonObject().get("id").getAsString();Class<? extends Entity> type=TYPES.get(name);
            // IDs follow the complete upstream list so adding another implementation never renumbers existing mobs.
            if(type!=null)EntityRegistry.registerModEntity(Content.id(name),type,"deeperdarker."+name,numeric,DeeperDarkerLegacy.INSTANCE,160,3,true);
            numeric++;
        }
    }
}
