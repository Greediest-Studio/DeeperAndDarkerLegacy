package com.kyanite.deeperdarker.legacy.content;

import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.common.*;
import net.minecraftforge.event.entity.player.UseHoeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.*;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class FarmingBlocks {
    @SubscribeEvent public static void hoe(UseHoeEvent event){
        World world=event.getWorld();BlockPos pos=event.getPos();
        if(world.getBlockState(pos).getBlock()!=Content.block("echo_soil")||!world.isAirBlock(pos.up()))return;
        if(!world.isRemote)world.setBlockState(pos,Content.block("echo_farmland").getDefaultState(),3);
        world.playSound(event.getEntityPlayer(),pos,net.minecraft.init.SoundEvents.ITEM_HOE_TILL,SoundCategory.BLOCKS,1,1);event.setResult(Event.Result.ALLOW);
    }
    public static final class Farmland extends Block {
        private static final AxisAlignedBB BOX=new AxisAlignedBB(0,0,0,1,.9375,1);
        Farmland(){super(Material.GROUND);setLightOpacity(255);}
        @Override public boolean isOpaqueCube(IBlockState state){return false;}
        @Override public boolean isFullCube(IBlockState state){return false;}
        @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess world,BlockPos pos){return BOX;}
        @Override public boolean canSustainPlant(IBlockState s,IBlockAccess world,BlockPos pos,EnumFacing facing,IPlantable plant){return facing==EnumFacing.UP&&plant.getPlant(world,pos.up()).getBlock()==Content.block("sculk_berry");}
        @Override public void neighborChanged(IBlockState s,World world,BlockPos pos,Block block,BlockPos from){if(world.getBlockState(pos.up()).getMaterial().isSolid()&&!(world.getBlockState(pos.up()).getBlock() instanceof BlockFenceGate))world.scheduleUpdate(pos,this,1);}
        @Override public void updateTick(World world,BlockPos pos,IBlockState state,Random random){if(world.getBlockState(pos.up()).getMaterial().isSolid()&&!(world.getBlockState(pos.up()).getBlock() instanceof BlockFenceGate))world.setBlockState(pos,Content.block("echo_soil").getDefaultState(),3);}
        @Override public void onFallenUpon(World world,BlockPos pos,Entity entity,float distance){
            if(!world.isRemote&&entity instanceof EntityLivingBase&&world.rand.nextFloat()<distance-.5&&entity.width*entity.width*entity.height>.512&&(entity instanceof EntityPlayer||net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world,entity)))world.setBlockState(pos,Content.block("echo_soil").getDefaultState(),3);entity.fall(distance,1);
        }
    }
    public static final class Berry extends BlockCrops {
        private static final PropertyInteger AGE2=PropertyInteger.create("age",0,2);
        Berry(){super();}
        @Override protected PropertyInteger getAgeProperty(){return AGE2;}
        @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,AGE2);}
        @Override public int getMaxAge(){return 2;}
        @Override protected Item getSeed(){return Content.item("sculk_berry_sprout");}
        @Override protected Item getCrop(){return Content.item("sculk_berry");}
        @Override protected boolean canSustainBush(IBlockState state){return state.getBlock()==Content.block("echo_farmland");}
        @Override public boolean canBlockStay(World world,BlockPos pos,IBlockState state){return canSustainBush(world.getBlockState(pos.down()));}
        @Override public IBlockState getStateFromMeta(int meta){return withAge(Math.min(meta,2));}
        @Override public AxisAlignedBB getBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){int age=getAge(state);double edge=(6-age*2)/16D;return new AxisAlignedBB(edge,-.0625,edge,1-edge,(age==0?3:age==1?5:10)/16D,1-edge);}
        @Override protected int getBonemealAgeIncrease(World world){return super.getBonemealAgeIncrease(world)/3;}
        @Override public void updateTick(World world,BlockPos pos,IBlockState state,Random random){
            if(!world.isAreaLoaded(pos,1))return;if(!canBlockStay(world,pos,state)){world.destroyBlock(pos,true);return;}
            int age=getAge(state);if(age>=2||random.nextInt(3)==0)return;
            if(ForgeHooks.onCropsGrowPre(world,pos,state,random.nextInt((int)(25/getGrowthChance(this,world,pos))+1)==0)){world.setBlockState(pos,withAge(age+1),2);ForgeHooks.onCropsGrowPost(world,pos,state,world.getBlockState(pos));}
        }
    }
    public static final class Geyser extends Block {
        Geyser(){super(Material.ROCK);}
        @Override public void onEntityWalk(World world,BlockPos pos,Entity entity){
            if(entity instanceof net.minecraft.entity.item.EntityXPOrb)return;
            entity.motionY=com.kyanite.deeperdarker.legacy.LegacyConfig.geyserVelocity;entity.velocityChanged=true;
            if(!world.isRemote){
                if(com.kyanite.deeperdarker.legacy.LegacyConfig.geyserSlowFalling&&entity instanceof EntityPlayer){net.minecraft.potion.Potion slow=net.minecraftforge.fml.common.registry.ForgeRegistries.POTIONS.getValue(new ResourceLocation("farmers_future_delight:slow_falling"));if(slow!=null)((EntityPlayer)entity).addPotionEffect(new net.minecraft.potion.PotionEffect(slow,125));}
                world.playSound(null,pos,net.minecraft.init.SoundEvents.BLOCK_LAVA_EXTINGUISH,SoundCategory.BLOCKS,2+world.rand.nextFloat(),world.rand.nextFloat()*.7F+.6F);
                ((WorldServer)world).spawnParticle(EnumParticleTypes.SMOKE_LARGE,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,5,.15,.5,.15,.05);
            }
        }
    }
    public static final class Tissue extends Block {
        Tissue(){super(Material.CLOTH);}
        @Override public void onFallenUpon(World world,BlockPos pos,Entity entity,float distance){entity.fall(distance,.2F);}
    }
    public static final class Cactus extends BlockCactus {
        @Override public boolean canBlockStay(World world,BlockPos pos){return world.getBlockState(pos.down()).getBlock()==Content.block("gloomy_sculk");}
        @Override public void updateTick(World world,BlockPos pos,IBlockState state,Random random){if(!canBlockStay(world,pos))world.destroyBlock(pos,true);}
        @Override public AxisAlignedBB getBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return new AxisAlignedBB(.0625,0,.0625,.9375,.875,.9375);}
        @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return new AxisAlignedBB(.0625,0,.0625,.9375,.8125,.9375);}
    }
}
