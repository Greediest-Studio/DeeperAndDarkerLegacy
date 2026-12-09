package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import com.kyanite.deeperdarker.legacy.entity.*;

public final class FunctionalBlocks {
    private FunctionalBlocks(){}
    public static final class Infested extends Block {
        Infested(){super(Material.ROCK);}
        @Override public void onEntityWalk(World w,BlockPos p,Entity e){
            if(!w.isRemote&&e instanceof EntityPlayer){
                w.setBlockState(p,ModernRegistry.state("minecraft:sculk"),3);((EntityPlayer)e).knockBack(e,1.5F,e.posX-p.getX(),e.posZ-p.getZ());
                ShriekWorm worm=new ShriekWorm(w);worm.setLocationAndAngles(p.getX()+.5,p.getY()+1,p.getZ()+.5,0,0);w.spawnEntity(worm);
            }
        }
        @Override public void harvestBlock(World w,EntityPlayer p,BlockPos pos,IBlockState state,TileEntity tile,ItemStack tool){
            super.harvestBlock(w,p,pos,state,tile,tool);
            if(!w.isRemote&&net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH,tool)==0){SculkLeech leech=new SculkLeech(w);leech.setLocationAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);w.spawnEntity(leech);}
        }
    }
    public static final class Lamp extends LegacyBlocks.Stateful {
        Lamp(JsonObject d){super(d,Material.GLASS);setDefaultState(with(getDefaultState(),"lit","true"));}
        @Override public int getLightValue(IBlockState s){return s==with(s,"lit","true")?15:0;}
    }
    public static class Fire extends LegacyBlocks.Stateful {
        Fire(JsonObject d){super(d,Material.FIRE);setLightOpacity(0);}
        @Override public boolean isOpaqueCube(IBlockState s){return false;}
        @Override public boolean isFullCube(IBlockState s){return false;}
        @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return NULL_AABB;}
        @Override public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.CUTOUT;}
        @Override public void onEntityCollision(World w,BlockPos p,IBlockState s,Entity e){if(!e.isImmuneToFire()){e.attackEntityFrom(DamageSource.IN_FIRE,2);e.setFire(8);}}
        @Override public void onBlockAdded(World w,BlockPos p,IBlockState s){w.scheduleUpdate(p,this,30+w.rand.nextInt(10));}
        @Override public void neighborChanged(IBlockState s,World w,BlockPos p,Block b,BlockPos from){if(!w.getBlockState(p.down()).isSideSolid(w,p.down(),EnumFacing.UP))w.setBlockToAir(p);}
        @Override public void updateTick(World w,BlockPos p,IBlockState s,Random r){
            if(!w.getGameRules().getBoolean("doFireTick"))return;
            if(!w.getBlockState(p.down()).isSideSolid(w,p.down(),EnumFacing.UP)){w.setBlockToAir(p);return;}
            if(name.equals("sculk_fire")&&w.getBlockState(p.down()).getBlock()!=Blocks.NETHERRACK&&r.nextInt(w.provider instanceof sculk.core.world.SculkWorldProvider?8:16)==0)w.setBlockState(p,ModernRegistry.state("minecraft:soul_fire"),3);
            else w.scheduleUpdate(p,this,30+r.nextInt(10));
        }
    }
    /** The five placeable souls are harmless, collectible flames, not sculk fire. */
    public static final class SoulFire extends Fire {
        SoulFire(JsonObject d){super(d);}
        private net.minecraft.item.Item soul(){return Content.item(name.substring(0,name.length()-5));}
        private boolean supported(World world,BlockPos pos){return world.getBlockState(pos.down()).isSideSolid(world,pos.down(),EnumFacing.UP);}
        @Override public boolean canPlaceBlockAt(World world,BlockPos pos){return world.isAirBlock(pos)&&supported(world,pos);}
        @Override public void onEntityCollision(World w,BlockPos p,IBlockState s,Entity e){}
        @Override public void onBlockAdded(World world,BlockPos pos,IBlockState state){if(!world.isRemote&&!supported(world,pos))world.destroyBlock(pos,true);}
        @Override public void neighborChanged(IBlockState s,World w,BlockPos p,Block b,BlockPos from){if(!w.isRemote&&!supported(w,p))w.destroyBlock(p,true);}
        @Override public void updateTick(World w,BlockPos p,IBlockState s,Random r){}
        @Override public net.minecraft.item.Item getItemDropped(IBlockState state,Random random,int fortune){return soul();}
        @Override public ItemStack getItem(World world,BlockPos pos,IBlockState state){return new ItemStack(soul());}
        @Override public void randomDisplayTick(IBlockState state,World world,BlockPos pos,Random random){
            if(random.nextInt(24)==0)world.playSound(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,SoundEvents.BLOCK_FIRE_AMBIENT,SoundCategory.BLOCKS,1+random.nextFloat(),random.nextFloat()*.7F+.3F,false);
            double r=.35,g=.75,b=1;
            if(name.startsWith("fortitude")){r=1;g=.2;b=.2;}else if(name.startsWith("corruption")){r=.15;g=.1;b=.2;}
            else if(name.startsWith("purity")){r=.5;g=1;b=.5;}else if(name.startsWith("virtue")){r=1;g=.4;b=.7;}
            for(int i=0;i<3;i++)world.spawnParticle(EnumParticleTypes.SPELL_MOB,pos.getX()+random.nextDouble(),pos.getY()+.5+random.nextDouble()*.5,pos.getZ()+random.nextDouble(),r,g,b);
        }
    }
}
