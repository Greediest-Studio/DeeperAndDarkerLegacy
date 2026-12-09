package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Common attack synchronization only; every species supplies its own AI and attributes. */
public abstract class DadCreature extends EntityMob implements AnimatedCreature {
    private int attackTick=Integer.MIN_VALUE;
    protected DadCreature(World world){super(world);}
    @Override public boolean attackEntityAsMob(Entity target){
        if(!world.isRemote)world.setEntityState(this,(byte)4);
        return super.attackEntityAsMob(target);
    }
    @Override public void handleStatusUpdate(byte status){
        if(status==4)attackTick=ticksExisted;else super.handleStatusUpdate(status);
    }
    @Override public float attackAge(float age){return attackTick==Integer.MIN_VALUE?Float.POSITIVE_INFINITY:(age-attackTick)/20F;}
    protected final void attributes(double health,double attack,double speed){
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(health);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(attack);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(speed);
    }
    @Override protected ResourceLocation getLootTable(){return Content.id("entities/"+net.minecraft.entity.EntityList.getKey(this).getPath());}
    // Modern Mob::checkMobSpawnRules does not require darkness for these source species.
    @Override protected boolean isValidLightLevel(){return true;}
}
