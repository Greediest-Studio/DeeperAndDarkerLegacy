package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class SculkLeech extends DadCreature {
    public SculkLeech(World world){super(world);setSize(.42F,.2F);}
    @Override protected void initEntityAI(){
        tasks.addTask(0,new EntityAISwimming(this));
        tasks.addTask(1,new EntityAIAttackMelee(this,1.1,true));
        tasks.addTask(2,new EntityAIWander(this,.5));
        targetTasks.addTask(1,new EntityAINearestAttackableTarget<>(this,EntityPlayer.class,true));
    }
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(4,1,.25);}
    @Override protected SoundEvent getHurtSound(DamageSource source){return Content.SOUNDS.get("entity.leech.hurt");}
    @Override public boolean attackEntityAsMob(Entity target){
        if(!world.isRemote&&target instanceof EntityPlayer)((EntityPlayer)target).addExperience(-4);
        return super.attackEntityAsMob(target);
    }
}
