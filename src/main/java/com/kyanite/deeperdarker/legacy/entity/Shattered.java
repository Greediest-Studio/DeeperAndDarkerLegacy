package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import xy177.farmersfuturedelight.common.vibration.*;

/** Blind mob: aggro originates in actual FFD vibrations or retaliation, never sight. */
public class Shattered extends DadCreature implements FFDVibrations.Receiver {
    private final SculkVibrationQueue signals=new SculkVibrationQueue();
    private BlockPos tracked,disturbance;
    public Shattered(World w){super(w);setSize(.8F,2.125F);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(50,6,.2);getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(3.5);getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(10);}
    @Override protected void initEntityAI(){
        tasks.addTask(0,new EntityAISwimming(this));tasks.addTask(1,new EntityAIAttackMelee(this,1.4,true));
        tasks.addTask(2,new EntityAIBase(){
            {setMutexBits(1);}
            @Override public boolean shouldExecute(){return disturbance!=null&&getAttackTarget()==null;}
            @Override public void startExecuting(){getNavigator().tryMoveToXYZ(disturbance.getX()+.5,disturbance.getY(),disturbance.getZ()+.5,1.2);}
            @Override public boolean shouldContinueExecuting(){if(getNavigator().noPath()){disturbance=null;return false;}return getAttackTarget()==null;}
            @Override public void resetTask(){getNavigator().clearPath();disturbance=null;}
        });
        tasks.addTask(3,new EntityAIWanderAvoidWater(this,1));tasks.addTask(4,new EntityAIWander(this,.6));targetTasks.addTask(1,new EntityAIHurtByTarget(this,false));
    }
    @Override public void onUpdate(){
        if(!world.isRemote){
            BlockPos position=getPosition();
            if(tracked==null||(tracked.getX()>>4)!=(position.getX()>>4)||(tracked.getZ()>>4)!=(position.getZ()>>4)){
                if(tracked!=null)FFDVibrations.untrack(world,this,tracked);tracked=position;FFDVibrations.track(world,this);
            }
            SculkVibrationQueue.Signal signal=signals.tick((WorldServer)world,vibrationPosition());
            if(signal!=null&&isEntityAlive()){
                SoundEvent sound=Content.SOUNDS.get(this instanceof Stalker?"entity.stalker.notice":"entity.shattered.notice");if(sound!=null)playSound(sound,2,1);
                Entity source=signal.source((WorldServer)world);
                if(validTarget(source)){setAttackTarget((EntityLivingBase)source);disturbance=null;}
                else{setAttackTarget(null);disturbance=new BlockPos(signal.origin);}
            }
        }
        super.onUpdate();
    }
    private boolean validTarget(Entity e){return e instanceof EntityLivingBase&&e!=this&&e.world==world&&e.isEntityAlive()&&!e.getIsInvulnerable()&&!Effects.isSculk(e)&&!(e instanceof EntityArmorStand)&&!isOnSameTeam(e)&&(!(e instanceof EntityPlayer)||!((EntityPlayer)e).isSpectator()&&!((EntityPlayer)e).capabilities.isCreativeMode);}
    private void untrack(){if(tracked!=null){FFDVibrations.untrack(world,this,tracked);tracked=null;}}
    @Override public void setDead(){untrack();super.setDead();}
    @Override public void onRemovedFromWorld(){untrack();super.onRemovedFromWorld();}
    @Override public BlockPos vibrationPosition(){return new BlockPos(posX,posY+getEyeHeight(),posZ);}
    @Override public int vibrationRadius(){return 16;}
    @Override public boolean canTriggerAvoidVibration(){return true;}
    @Override public boolean accepts(FFDVibrations.Event event,int frequency,BlockPos pos,Entity source){return !isAIDisabled()&&isEntityAlive()&&signals.canReceive()&&world.getWorldBorder().contains(pos)&&frequency>0&&(!(source instanceof EntityLivingBase)||validTarget(source));}
    @Override public void offer(FFDVibrations.Event event,int frequency,Vec3d pos,Entity source,float distance,long tick){signals.offer(event,frequency,pos,source,distance,tick);}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setTag("Vibration",signals.write());}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);signals.read(n.getCompoundTag("Vibration"));}
    @Override protected float getSoundVolume(){return .15F;}
    @Override protected SoundEvent getAmbientSound(){return Content.SOUNDS.get("entity.shattered.ambient");}
    @Override protected SoundEvent getDeathSound(){return Content.SOUNDS.get("entity.shattered.death");}
    @Override protected SoundEvent getHurtSound(DamageSource source){return Content.SOUNDS.get("entity.shattered.hurt");}
    @Override protected void dropLoot(boolean hit,int looting,DamageSource source){super.dropLoot(hit,looting,source);if(getClass()==Shattered.class&&source.getTrueSource() instanceof EntityCreeper){EntityCreeper creeper=(EntityCreeper)source.getTrueSource();if(creeper.ableToCauseSkullDrop()){creeper.incrementDroppedSkulls();dropItem(Content.item("shattered_head"),1);}}}
}
