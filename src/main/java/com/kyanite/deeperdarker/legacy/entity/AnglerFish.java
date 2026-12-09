package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import xy177.farmersfuturedelight.common.entity.*;

public final class AnglerFish extends EntityAbstractFish implements AnimatedCreature {
    private int attackTick=Integer.MIN_VALUE;
    public AnglerFish(World world){super(world);setSize(.7F,.4F);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(6);getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.5);getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(3);}
    private boolean wetTarget(){return getAttackTarget()!=null&&getAttackTarget().isInWater();}
    @Override protected void initEntityAI(){
        tasks.addTask(0,new EntityAIBase(){
            private int cooldown,repath;{setMutexBits(3);}
            @Override public boolean shouldExecute(){return wetTarget()&&getAttackTarget().isEntityAlive();}
            @Override public void updateTask(){
                EntityLivingBase target=getAttackTarget();getLookHelper().setLookPositionWithEntity(target,30,30);
                if(--repath<=0){repath=10;getNavigator().tryMoveToEntityLiving(target,1.5);}
                if(cooldown>0)cooldown--;
                if(cooldown==0&&getDistanceSq(target)<=width*width*4+target.width&&getEntitySenses().canSee(target)){attackEntityAsMob(target);cooldown=20;}
            }
            @Override public void resetTask(){getNavigator().clearPath();setAttackTarget(null);}
        });
        tasks.addTask(1,new EntityAIBase(){
            private BlockPos target;{setMutexBits(1);}
            @Override public boolean shouldExecute(){if(!isInWater()||getAttackTarget()!=null||rand.nextInt(40)!=0)return false;for(int n=0;n<10;n++){BlockPos pos=getPosition().add(rand.nextInt(11)-5,rand.nextInt(5)-2,rand.nextInt(11)-5);if(world.getBlockState(pos).getMaterial()==Material.WATER){target=pos;return true;}}return false;}
            @Override public void startExecuting(){getNavigator().tryMoveToXYZ(target.getX()+.5,target.getY()+.5,target.getZ()+.5,1);}
            @Override public boolean shouldContinueExecuting(){return !getNavigator().noPath()&&getAttackTarget()==null;}
        });
        targetTasks.addTask(0,new EntityAIBase(){
            private EntityLivingBase found;
            @Override public boolean shouldExecute(){
                if(getAttackTarget()!=null||rand.nextInt(10)!=0)return false;
                double nearest=256;found=null;
                for(EntityLivingBase e:world.getEntitiesWithinAABB(EntityLivingBase.class,getEntityBoundingBox().grow(16,8,16),e->e!=null&&e.isEntityAlive()&&e.isInWater()&&(e instanceof EntityCod||e instanceof EntitySalmon||e instanceof EntityPlayer&&!((EntityPlayer)e).isSpectator()&&!((EntityPlayer)e).capabilities.isCreativeMode))){
                    double distance=getDistanceSq(e);if(distance<nearest&&getEntitySenses().canSee(e)){nearest=distance;found=e;}
                }return found!=null;
            }
            @Override public void startExecuting(){setAttackTarget(found);}
            @Override public boolean shouldContinueExecuting(){return wetTarget()&&getAttackTarget().isEntityAlive()&&getDistanceSq(getAttackTarget())<256;}
            @Override public void resetTask(){setAttackTarget(null);}
        });
    }
    @Override public boolean attackEntityAsMob(Entity e){world.setEntityState(this,(byte)4);boolean hit=e.attackEntityFrom(DamageSource.causeMobDamage(this),(float)getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());if(hit)applyEnchantments(this,e);return hit;}
    @Override protected ItemStack getBucketStack(){return ItemStack.EMPTY;}
    @Override public boolean processInteract(EntityPlayer p,EnumHand h){return false;}
    @Override public boolean getCanSpawnHere(){BlockPos p=getPosition();return water(p)&&water(p.down())&&water(p.up());}
    private boolean water(BlockPos p){return world.getBlockState(p).getMaterial()==Material.WATER&&!(world.getBlockState(p).getBlock() instanceof com.kyanite.deeperdarker.legacy.content.Acid);}
    @Override protected SoundEvent getHurtSound(DamageSource damage){return Content.SOUNDS.get("entity.angler_fish.hurt");}
    @Override protected SoundEvent getFlopSound(){return Content.SOUNDS.get("entity.angler_fish.flop");}
    @Override protected SoundEvent getDeathSound(){return Content.SOUNDS.get("entity.angler_fish.death");}
    @Override protected ResourceLocation getLootTable(){return Content.id("entities/angler_fish");}
    @Override public void handleStatusUpdate(byte status){if(status==4)attackTick=ticksExisted;else super.handleStatusUpdate(status);}
    @Override public float attackAge(float age){return attackTick==Integer.MIN_VALUE?Float.POSITIVE_INFINITY:(age-attackTick)/20F;}
}
