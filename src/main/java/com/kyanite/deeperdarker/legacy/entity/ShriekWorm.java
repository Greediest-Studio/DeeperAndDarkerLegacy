package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class ShriekWorm extends DadCreature {
    private static final DataParameter<Boolean> ASLEEP=EntityDataManager.createKey(ShriekWorm.class,DataSerializers.BOOLEAN);
    private int idle;
    public ShriekWorm(World w){super(w);setSize(1,5.7F);}
    @Override protected void entityInit(){super.entityInit();dataManager.register(ASLEEP,false);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(100,7,0);getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);}
    @Override protected void initEntityAI(){tasks.addTask(0,new EntityAIAttackMelee(this,0,true));targetTasks.addTask(0,new EntityAINearestAttackableTarget<>(this,EntityPlayer.class,true));}
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();
        if(!world.isRemote){EntityPlayer player=world.getNearestAttackablePlayer(this,5,5);
            if(player!=null){idle=0;dataManager.set(ASLEEP,false);}else if(++idle>200){idle=200;dataManager.set(ASLEEP,true);setAttackTarget(null);}}
        float h=asleep()?1.6F:5.7F;if(height!=h)setSize(1,h);
    }
    public boolean asleep(){return dataManager.get(ASLEEP);}
    @Override public boolean canBePushed(){return false;}
    @Override public boolean isPushedByWater(){return false;}
    @Override public void knockBack(Entity e,float strength,double x,double z){}
    @Override protected SoundEvent getAmbientSound(){return Content.SOUNDS.get("entity.shriek_worm.ambient");}
    @Override protected SoundEvent getDeathSound(){return Content.SOUNDS.get("entity.shriek_worm.death");}
    @Override protected SoundEvent getHurtSound(DamageSource source){return Content.SOUNDS.get("entity.shriek_worm.hurt");}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setInteger("IdleTime",idle);n.setBoolean("Asleep",asleep());}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);idle=n.getInteger("IdleTime");dataManager.set(ASLEEP,n.getBoolean("Asleep"));}
}
