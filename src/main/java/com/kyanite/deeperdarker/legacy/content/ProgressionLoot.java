package com.kyanite.deeperdarker.legacy.content;

import com.kyanite.deeperdarker.legacy.LegacyConfig;
import net.minecraft.world.storage.loot.*;
import net.minecraft.world.storage.loot.conditions.*;
import net.minecraft.world.storage.loot.functions.*;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class ProgressionLoot {
    @SubscribeEvent public static void load(LootTableLoadEvent event){
        String path=event.getName().getPath(),namespace=event.getName().getNamespace();
        if(!namespace.equals("minecraft")&&!namespace.equals("farmers_future_delight"))return;
        if(path.equals("entities/warden")&&LegacyConfig.addWardenDrops){
            add(event,"warden_carapace",1,3,1);add(event,"heart_of_the_deep",1,1,1);
        }
        if(path.equals("chests/ancient_city")&&LegacyConfig.addAncientCityLoot){
            add(event,"warden_carapace",1,1,.2F);add(event,"warden_upgrade_smithing_template",1,1,.2F);
        }
    }
    private static void add(LootTableLoadEvent event,String name,int min,int max,float chance){
        String key="deeperdarker_"+name;if(event.getTable().getPool(key)!=null)return;
        LootEntry item=new LootEntryItem(Content.item(name),1,0,new LootFunction[]{new SetCount(new LootCondition[0],new RandomValueRange(min,max))},new LootCondition[0],key);
        event.getTable().addPool(new LootPool(new LootEntry[]{item},chance>=1?new LootCondition[0]:new LootCondition[]{new RandomChance(chance)},new RandomValueRange(1),new RandomValueRange(0),key));
    }
}
