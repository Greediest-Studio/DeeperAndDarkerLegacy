package com.kyanite.deeperdarker.legacy;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.*;
import com.kyanite.deeperdarker.legacy.content.Content;
import com.kyanite.deeperdarker.legacy.world.OthersideBiomes;

@Mod(modid=DeeperDarkerLegacy.MODID,name="Deeper And Darker Legacy",version="1.0.0",
        acceptedMinecraftVersions="[1.12.2]",
        dependencies="required-after:forge@[14.23.5.2859,);required-after:farmers_future_delight@[1.7.2,);required-after:sculk_core@[1.0.0,);after:sculks_of_arda")
public final class DeeperDarkerLegacy {
    static { net.minecraftforge.fluids.FluidRegistry.enableUniversalBucket(); }
    public static final String MODID="deeperdarker";
    @Mod.Instance(MODID) public static DeeperDarkerLegacy INSTANCE;
    @SidedProxy(clientSide="com.kyanite.deeperdarker.legacy.client.ClientProxy",serverSide="com.kyanite.deeperdarker.legacy.CommonProxy")
    public static CommonProxy PROXY;
    @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) {
        LegacyConfig.load(event.getSuggestedConfigurationFile());
        PlayerActions.init();
        com.kyanite.deeperdarker.legacy.entity.EntityContent.init();
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.MazeBlocks.Destination.class,Content.id("return_statue"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.Amber.Contents.class,Content.id("crystallized_amber"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.DeadMansChest.Storage.class,Content.id("dead_mans_chest"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.SculkAltar.Storage.class,Content.id("sculk_altar"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.BloomingStem.Growth.class,Content.id("growing_stem"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.ShatteredHead.HeadTile.class,Content.id("shattered_head"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.SculkJaw.Storage.class,Content.id("sculk_jaw"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.kyanite.deeperdarker.legacy.content.DarkFountain.Fountain.class,Content.id("dark_fountain"));
        PROXY.preInit();
    }
    @Mod.EventHandler public void init(FMLInitializationEvent event) {
        com.kyanite.deeperdarker.legacy.content.SculkTransmitter.init();
        OthersideBiomes.init();
        com.kyanite.deeperdarker.legacy.content.Effects.init();
        com.kyanite.deeperdarker.legacy.content.LegacyLoot.init();
        Content.ITEMS.values().forEach(item->{
            if(item instanceof net.minecraft.item.ItemArmor)xy177.farmersfuturedelight.api.ArmorTrims.registerArmor(item,((net.minecraft.item.ItemArmor)item).armorType,null);
        });
        sculk.core.api.SculkPortalActivators.register(Content.id("heart_of_the_deep"),
                stack->stack.getItem()==Content.item("heart_of_the_deep"),(player,stack)->stack.shrink(1));
        sculk.core.api.SculkPortalActivators.register(Content.id("otherside_fire_striker"),
                stack->stack.getItem()==Content.item("otherside_fire_striker"),(player,stack)->stack.damageItem(1,player));
        PROXY.init();
    }
}
