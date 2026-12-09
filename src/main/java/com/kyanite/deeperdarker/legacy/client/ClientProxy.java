package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.CommonProxy;
import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import java.util.*;

@Mod.EventBusSubscriber(modid="deeperdarker",value=Side.CLIENT)
public final class ClientProxy extends CommonProxy {
    @Override public void preInit(){EntityRenderers.register();}
    @Override public void init(){
        EquipmentRenderers.init();
        ShatteredHeadRenderer.register();
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(SculkAltar.Storage.class,new AltarRenderer());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(DarkFountain.Fountain.class,new DarkFountainRenderer());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(Amber.Contents.class,new AmberRenderer());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(DeadMansChest.Storage.class,new DeadChestRenderer());
        Content.item("dead_mans_chest").setTileEntityItemStackRenderer(new net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer(){
            private final DeadMansChest.Storage tile=new DeadMansChest.Storage();
            @Override public void renderByItem(net.minecraft.item.ItemStack stack,float partial){net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.instance.render(tile,0,0,0,partial);}
        });
        Content.ITEMS.values().forEach(item->{if(item instanceof SpawnEgg)net.minecraft.client.Minecraft.getMinecraft().getItemColors().registerItemColorHandler((stack,tint)->tint==0?((SpawnEgg)item).primary:((SpawnEgg)item).secondary,item);});
    }
    @SubscribeEvent public static void models(ModelRegistryEvent event){
        Content.ITEMS.forEach((name,item)->ModelLoader.setCustomModelResourceLocation(item,0,new ModelResourceLocation(Content.id(name),"inventory")));
        Content.BLOCKS.forEach((name,block)->ModelLoader.setCustomStateMapper(block,new StateMapperBase(){
            @Override protected ModelResourceLocation getModelResourceLocation(IBlockState state){
                if(block instanceof Acid)return new ModelResourceLocation(Content.id("acid"),"fluid");
                if(block instanceof SculkAltar)return new ModelResourceLocation(Content.id("sculk_altar"),"normal");
                if(block instanceof DarkFountain)return new ModelResourceLocation(block.getRegistryName(),"normal");
                if(block instanceof UtilityBlocks.Ore)return new ModelResourceLocation(block.getRegistryName(),"normal");
                if(block instanceof UtilityBlocks.Torch){
                    net.minecraft.util.EnumFacing facing=state.getValue(net.minecraft.block.BlockTorch.FACING);
                    return facing==net.minecraft.util.EnumFacing.UP?new ModelResourceLocation(Content.id("sculk_torch"),"normal"):
                            new ModelResourceLocation(Content.id("sculk_wall_torch"),"facing="+facing.getName());
                }
                if(block instanceof AncientVase)return new ModelResourceLocation(Content.id("ancient_vase"),"normal");
                if(block instanceof Amber)return new ModelResourceLocation(block.getRegistryName(),"normal");
                if(block instanceof FarmingBlocks.Cactus)return new ModelResourceLocation(block.getRegistryName(),"normal");
                if(block instanceof DeadMansChest)return new ModelResourceLocation(block.getRegistryName(),"normal");
                Map<IProperty<?>,Comparable<?>> props=new LinkedHashMap<>(state.getProperties());
                props.keySet().removeIf(p->p.getName().equals("variant")||p.getName().equals("check_decay")||p.getName().equals("decayable")||p.getName().equals("waterlogged")
                        || block instanceof LegacyBlocks.Leaves && (p == LegacyBlocks.Leaves.DISTANCE || p == LegacyBlocks.Leaves.PERSISTENT));
                if(block instanceof net.minecraft.block.BlockDoor)props.remove(net.minecraft.block.BlockDoor.POWERED);
                if(block instanceof net.minecraft.block.BlockFenceGate)props.remove(net.minecraft.block.BlockFenceGate.POWERED);
                if(block instanceof BloomingStem)props.remove(BloomingStem.AGE);
                if(block instanceof MazeBlocks.Statue)props.remove(MazeBlocks.Statue.ENABLED);
                return new ModelResourceLocation(block.getRegistryName(),getPropertyString(props));
            }
        }));
    }
}
