package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class SculkJaw extends LegacyBlocks.Stateful {
    SculkJaw(JsonObject d){super(d,Material.ROCK);setDefaultState(with(with(getDefaultState(),"can_bite","true"),"biting","false"));}
    @Override public boolean hasTileEntity(IBlockState s){return true;}
    @Override public TileEntity createTileEntity(World w,IBlockState s){return new Storage();}
    private boolean biting(IBlockState s){return s==with(s,"biting","true");}
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return biting(s)?NULL_AABB:FULL_BLOCK_AABB;}
    private void bite(World world,BlockPos pos,Entity entity){
        if(world.isRemote||!(entity instanceof EntityLivingBase)||Effects.isSculk(entity))return;
        if(entity instanceof EntityPlayer&&(((EntityPlayer)entity).capabilities.isCreativeMode||entity.isSneaking()))return;
        IBlockState state=world.getBlockState(pos);if(state==with(state,"can_bite","false"))return;
        if(entity.attackEntityFrom(new DamageSource("deeperdarker.bite"),3)&&entity instanceof EntityPlayer){
            EntityPlayer player=(EntityPlayer)entity;int amount=Math.min(player.experienceTotal,4);player.addExperience(-amount);
            TileEntity tile=world.getTileEntity(pos);if(tile instanceof Storage){((Storage)tile).experience+=amount;tile.markDirty();}
        }
        if(!biting(state)){world.setBlockState(pos,with(state,"biting","true"),3);world.scheduleUpdate(pos,this,35);}
    }
    @Override public void onEntityWalk(World w,BlockPos p,Entity e){bite(w,p,e);}
    @Override public void onEntityCollision(World w,BlockPos p,IBlockState s,Entity e){bite(w,p,e);}
    @Override public void updateTick(World w,BlockPos p,IBlockState s,Random r){w.setBlockState(p,with(s,"biting","false"),3);}
    @Override public void breakBlock(World w,BlockPos p,IBlockState s){TileEntity t=w.getTileEntity(p);if(!w.isRemote&&t instanceof Storage)dropXpOnBlockBreak(w,p,((Storage)t).experience);super.breakBlock(w,p,s);w.removeTileEntity(p);}
    public static final class Storage extends TileEntity {
        int experience;
        @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){super.writeToNBT(tag);tag.setInteger("experience",experience);return tag;}
        @Override public void readFromNBT(NBTTagCompound tag){super.readFromNBT(tag);experience=Math.max(0,tag.getInteger("experience"));}
        @Override public boolean shouldRefresh(World w,BlockPos p,IBlockState old,IBlockState next){return old.getBlock()!=next.getBlock();}
    }
}
