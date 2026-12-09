package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.EntityIllusionIllager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.*;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.*;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.*;

/** Source inherits Illusioner spells and bow AI, both already present in 1.12.2. */
public final class Overcaster extends EntityIllusionIllager {
    private final BossInfoServer boss=new BossInfoServer(getDisplayName(),BossInfo.Color.BLUE,BossInfo.Overlay.NOTCHED_20);
    public Overcaster(World w){super(w);boss.setDarkenSky(true);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(1000);getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(15);getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).setBaseValue(7);getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(100);getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);}
    @Override public void attackEntityWithRangedAttack(EntityLivingBase target,float distance){
        EntityTippedArrow arrow=new EntityTippedArrow(world,this);arrow.addEffect(new PotionEffect(MobEffects.SLOWNESS,600));
        double x=target.posX-posX,z=target.posZ-posZ,y=target.getEntityBoundingBox().minY+target.height/3-arrow.posY;
        arrow.shoot(x,y+MathHelper.sqrt(x*x+z*z)*.2,z,1.6F,14-world.getDifficulty().getId()*4);
        playSound(SoundEvents.ENTITY_SKELETON_SHOOT,1,1/(rand.nextFloat()*.4F+.8F));world.spawnEntity(arrow);
    }
    @Override public void onLivingUpdate(){super.onLivingUpdate();if(!world.isRemote)boss.setPercent(getHealth()/getMaxHealth());}
    @Override public void addTrackingPlayer(EntityPlayerMP p){super.addTrackingPlayer(p);boss.addPlayer(p);}
    @Override public void removeTrackingPlayer(EntityPlayerMP p){super.removeTrackingPlayer(p);boss.removePlayer(p);}
    @Override public void setCustomNameTag(String name){super.setCustomNameTag(name);if(boss!=null)boss.setName(getDisplayName());}
    @Override protected ResourceLocation getLootTable(){return Content.id("entities/overcaster");}
}
