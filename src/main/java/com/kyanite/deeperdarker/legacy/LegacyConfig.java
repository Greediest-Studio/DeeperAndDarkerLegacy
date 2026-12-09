package com.kyanite.deeperdarker.legacy;

import net.minecraftforge.common.config.Configuration;

/** Forge equivalents of the source's gameplay settings. Shared world settings stay in Core. */
public final class LegacyConfig {
    public static float vaseSpawnChance=.16F,staffDamage=50,geyserVelocity=2.5F;
    public static double vaseLeechChance=.7,staffKnockback=1,elytraBoost=2;
    public static int staffCooldown=20,staffRange=40,elytraCooldown=600,snapperDropLimit=8,millipedeSize=30,transmitterConfirmation=3;
    public static boolean geyserSlowFalling=false,addWardenDrops=true,addAncientCityLoot=true;
    private LegacyConfig(){}
    public static void load(java.io.File file){
        Configuration c=new Configuration(file);c.load();String s="server";
        vaseSpawnChance=c.getFloat("spawnSomethingFromAncientVaseChance",s,.16F,0,1,"Chance that breaking an unsafe ancient vase spawns mobs.");
        vaseLeechChance=c.getFloat("sculkLeechesFromAncientVaseChance",s,.7F,0,1,"Leech probability among vase mob spawns; otherwise Stalker.");
        geyserSlowFalling=c.getBoolean("geysersApplySlowFalling",s,false,"Apply FFD Slow Falling for 125 ticks after a launch.");
        geyserVelocity=c.getFloat("geyserLaunchVelocity",s,2.5F,0,20,"Vertical launch velocity.");
        staffDamage=c.getFloat("sonorousStaffDamage",s,50,1,128,"Maximum charged sonic damage.");
        staffKnockback=c.getFloat("sonorousStaffKnockback",s,1,1,128,"Sonic knockback multiplier.");
        staffCooldown=c.getInt("sonorousStaffCooldown",s,20,0,32767,"Cooldown in ticks.");
        staffRange=c.getInt("sonorousStaffRange",s,40,1,512,"Maximum sonic range.");
        elytraCooldown=c.getInt("soulElytraCooldown",s,600,-1,32767,"Boost cooldown; -1 disables boosting.");
        elytraBoost=c.getFloat("soulElytraBoostStrength",s,2,1,128,"Soul elytra boost strength.");
        snapperDropLimit=c.getInt("snapperDropLimit",s,8,-1,32,"Books per tamed snapper; -1 means unlimited.");
        millipedeSize=c.getInt("sculkMillipedeSize",s,30,1,128,"Maximum natural millipede segment count.");
        addWardenDrops=c.getBoolean("addWardenDrops",s,true,"Add DAD progression drops to Warden loot.");
        addAncientCityLoot=c.getBoolean("addAncientCityLoot",s,true,"Add DAD progression loot to ancient city chests.");
        transmitterConfirmation=c.getInt("sculkTransmitterLinkCooldownSeconds","client",3,0,10,"Confirmation window for replacing or clearing a transmitter link.");
        if(c.hasChanged())c.save();
    }
}
