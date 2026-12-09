package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Vanilla-style placement and harvesting, preserving the source registry names. */
public final class UtilityBlocks {
    private UtilityBlocks(){}
    public static final class Torch extends BlockTorch {
        Torch(){super();}
        @Override public Item getItemDropped(IBlockState state,Random random,int fortune){return Content.item("sculk_torch");}
        @Override public ItemStack getItem(World world,BlockPos pos,IBlockState state){return new ItemStack(Content.item("sculk_torch"));}
        @Override public void randomDisplayTick(IBlockState state,World world,BlockPos pos,Random random){
            EnumFacing facing=state.getValue(FACING);double x=pos.getX()+.5,y=pos.getY()+.7,z=pos.getZ()+.5;
            if(facing.getAxis().isHorizontal()){x-=facing.getXOffset()*.27;y+=.22;z-=facing.getZOffset()*.27;}
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL,x,y,z,0,0,0);
            world.spawnParticle(EnumParticleTypes.SPELL_MOB,x,y,z,.05,.8,.85);
        }
    }
    public static final class TorchItem extends ItemBlock {
        TorchItem(){super(Content.block("sculk_torch"));}
        @Override public boolean placeBlockAt(ItemStack stack,EntityPlayer player,World world,BlockPos pos,EnumFacing side,float x,float y,float z,IBlockState placement){
            EnumFacing facing=placement.getValue(BlockTorch.FACING);
            Block target=Content.block(facing==EnumFacing.UP?"sculk_torch":"sculk_wall_torch");
            return super.placeBlockAt(stack,player,world,pos,side,x,y,z,target.getDefaultState().withProperty(BlockTorch.FACING,facing));
        }
    }
    public static class Ore extends LegacyBlocks.Stateful {
        private final boolean redstone;
        Ore(JsonObject definition,boolean redstone){super(definition,Material.ROCK);this.redstone=redstone;setTickRandomly(redstone);}
        @Override public int getLightValue(IBlockState state){return redstone&&state==with(state,"lit","true")?9:0;}
        @Override public int getExpDrop(IBlockState state,IBlockAccess world,BlockPos pos,int fortune){
            Random random=world instanceof World?((World)world).rand:RANDOM;
            if(redstone)return 1+random.nextInt(5);
            if(name.endsWith("_coal_ore"))return 1+random.nextInt(4);
            if(name.endsWith("_lapis_ore"))return 4+random.nextInt(5);
            if(name.endsWith("_emerald_ore")||name.endsWith("_diamond_ore"))return 5+random.nextInt(6);
            return 0;
        }
        private void light(World world,BlockPos pos){
            if(!redstone)return;
            if(!world.isRemote){IBlockState state=world.getBlockState(pos);if(state.getBlock()==this)world.setBlockState(pos,with(state,"lit","true"),3);}
        }
        @Override public void onBlockClicked(World world,BlockPos pos,EntityPlayer player){light(world,pos);super.onBlockClicked(world,pos,player);}
        @Override public void onEntityWalk(World world,BlockPos pos,Entity entity){light(world,pos);super.onEntityWalk(world,pos,entity);}
        @Override public boolean onBlockActivated(World world,BlockPos pos,IBlockState state,EntityPlayer player,EnumHand hand,EnumFacing facing,float x,float y,float z){light(world,pos);return false;}
        @Override public void updateTick(World world,BlockPos pos,IBlockState state,Random random){if(redstone&&!world.isRemote)world.setBlockState(pos,with(state,"lit","false"),3);}
        @Override public void randomDisplayTick(IBlockState state,World world,BlockPos pos,Random random){
            if(redstone&&state==with(state,"lit","true"))for(EnumFacing side:EnumFacing.values())if(!world.getBlockState(pos.offset(side)).isOpaqueCube())
                world.spawnParticle(EnumParticleTypes.REDSTONE,pos.getX()+.5+side.getXOffset()*.55,pos.getY()+.5+side.getYOffset()*.55,pos.getZ()+.5+side.getZOffset()*.55,0,0,0);
        }
    }
    public static final class RedstoneOre extends Ore {
        private static final net.minecraft.block.properties.PropertyBool LIT=net.minecraft.block.properties.PropertyBool.create("lit");
        RedstoneOre(JsonObject definition){super(definition,true);}
        @Override protected net.minecraft.block.state.BlockStateContainer createBlockState(){return new net.minecraft.block.state.BlockStateContainer(this,LIT);}
    }
    public static final class Tubers extends LegacyBlocks.Stateful {
        Tubers(JsonObject definition){super(definition,Material.PLANTS);setLightOpacity(0);}
        private boolean supported(World world,BlockPos pos){Block ground=world.getBlockState(pos.down()).getBlock();return ground==Blocks.SNOW||ground==Content.block("snowy_sculk_permafrost")||ground==Content.block("sculk_stone");}
        private IBlockState snowy(World world,BlockPos pos,IBlockState state){Block below=world.getBlockState(pos.down()).getBlock();return with(state,"snowy",Boolean.toString(below==Blocks.SNOW||below==Content.block("snowy_sculk_permafrost")));}
        @Override public boolean canPlaceBlockAt(World world,BlockPos pos){return super.canPlaceBlockAt(world,pos)&&supported(world,pos);}
        @Override public IBlockState getStateForPlacement(World world,BlockPos pos,EnumFacing face,float x,float y,float z,int meta,EntityLivingBase player,EnumHand hand){return snowy(world,pos,getDefaultState());}
        @Override public void neighborChanged(IBlockState state,World world,BlockPos pos,Block changed,BlockPos from){
            if(world.isRemote)return;if(!supported(world,pos))world.destroyBlock(pos,true);else world.setBlockState(pos,snowy(world,pos,state),2);
        }
        @Override public boolean isFullCube(IBlockState state){return false;}
        @Override public boolean isOpaqueCube(IBlockState state){return false;}
        @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return NULL_AABB;}
        @Override public AxisAlignedBB getBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return new AxisAlignedBB(0,0,0,1,.75,1);}
        @Override public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.CUTOUT;}
    }
}
