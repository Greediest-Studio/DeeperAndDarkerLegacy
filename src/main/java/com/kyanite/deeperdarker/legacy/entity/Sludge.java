package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class Sludge extends EntitySlime {
    public Sludge(World world){super(world);}
    @Override protected EntitySlime createInstance(){return new Sludge(world);}
    private SoundEvent sound(String event){return Content.SOUNDS.get("entity.sludge."+event+(getSlimeSize()<=1?"_small":""));}
    @Override protected SoundEvent getHurtSound(DamageSource source){return sound("hurt");}
    @Override protected SoundEvent getDeathSound(){return sound("death");}
    @Override protected SoundEvent getSquishSound(){return sound("squish");}
    @Override protected SoundEvent getJumpSound(){return sound("jump");}
    @Override protected ResourceLocation getLootTable(){return Content.id("entities/sludge");}
    @Override protected boolean spawnCustomParticles(){
        int size=getSlimeSize();for(int i=0;i<size*8;i++){
            float angle=rand.nextFloat()*(float)Math.PI*2,r=rand.nextFloat()*.5F+.5F;
            world.spawnParticle(EnumParticleTypes.BLOCK_CRACK,posX+Math.sin(angle)*size*.5*r,getEntityBoundingBox().minY,posZ+Math.cos(angle)*size*.5*r,0,0,0,
                    net.minecraft.block.Block.getStateId(Content.block("blooming_moss_block").getDefaultState()));
        }return true;
    }
}
