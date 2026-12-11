package com.kyanite.deeperdarker.legacy.content;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.*;

public final class Acid extends BlockFluidClassic {
    public static final Fluid FLUID=createFluid();
    private static Fluid createFluid(){
        Fluid fluid=new Fluid("deeperdarker_acid",Content.id("block/acid_still"),Content.id("block/acid_flow")).setLuminosity(15).setDensity(1200).setViscosity(1600);
        if(!FluidRegistry.registerFluid(fluid)) fluid=FluidRegistry.getFluid(fluid.getName());
        FluidRegistry.addBucketForFluid(fluid);
        return fluid;
    }
    public static ItemStack bucket(int count) {
        ItemStack stack=FluidUtil.getFilledBucket(new FluidStack(FLUID,Fluid.BUCKET_VOLUME));
        stack.setCount(count);
        return stack;
    }
    public Acid(){super(FLUID,Material.WATER);setQuantaPerBlock(4);setTickRate(10);setLightLevel(1);setLightOpacity(1);}
    /** Pulsar samples emission before the chunk is published to the world.
     * Forge's default implementation re-reads this position through World and
     * recursively generates the same chunk. The supplied state already holds
     * the fluid level; retain Forge's depth-scaled emission without that read.
     */
    @Override public int getLightValue(IBlockState state,net.minecraft.world.IBlockAccess world,BlockPos pos){
        return (int)((quantaPerBlock-state.getValue(LEVEL))/quantaPerBlockFloat*maxScaledLight);
    }
    private boolean react(World w,BlockPos p,IBlockState state){
        for(EnumFacing face:EnumFacing.values()){
            if(face==EnumFacing.DOWN)continue;
            BlockPos adjacent=p.offset(face);
            // Population can place a source at the edge of its loaded region.
            // The fluid tick or a later neighbor update handles that boundary.
            if(!w.isBlockLoaded(adjacent,false))continue;
            IBlockState neighbor=w.getBlockState(adjacent);
            if(neighbor.getBlock()==this)continue;
            Material other=neighbor.getMaterial();
            boolean source=state.getValue(LEVEL)==0;
            if(other==Material.WATER){w.setBlockState(p,source?Content.block("sculk_stone").getDefaultState():ModernRegistry.state("minecraft:sculk"),3);return true;}
            if(other==Material.LAVA){w.setBlockState(p,Content.block(source?"sculk_basalt":"sculk_stone").getDefaultState(),3);return true;}
        }return false;
    }
    @Override public void onBlockAdded(World w,BlockPos p,IBlockState state){if(!react(w,p,state))super.onBlockAdded(w,p,state);}
    @Override public void neighborChanged(IBlockState state,World w,BlockPos p,Block b,BlockPos from){if(!react(w,p,state))super.neighborChanged(state,w,p,b,from);}
    @Override public void updateTick(World w,BlockPos p,IBlockState state,Random r){if(!react(w,p,state))super.updateTick(w,p,state,r);}
    @Override public void onEntityCollision(World w,BlockPos p,IBlockState state,Entity entity){
        if(w.isRemote||Effects.tagged(entity,"acid_immune"))return;
        if(entity instanceof EntityItem){ItemStack stack=((EntityItem)entity).getItem();if(stack.hasTagCompound()&&stack.getTagCompound().getBoolean("deeperdarker:acid_resistant"))return;}
        if(entity instanceof EntityLivingBase){boolean protectedArmor=true;for(ItemStack armor:((EntityLivingBase)entity).getArmorInventoryList())protectedArmor&=LegacyRecipes.isInTag(armor,"deeperdarker:acid_immune_armor");if(protectedArmor)return;}
        entity.fallDistance=0;entity.attackEntityFrom(new DamageSource("deeperdarker.acid"),5);
    }
}
