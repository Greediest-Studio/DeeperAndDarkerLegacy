package com.kyanite.deeperdarker.legacy.content;

import com.kyanite.deeperdarker.legacy.entity.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.stats.StatList;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

public final class BoatItem extends Item {
    private final boolean chest;private final String wood;
    public BoatItem(String name){chest=name.endsWith("_chest_boat");wood=name.substring(0,name.length()-(chest?11:5));setMaxStackSize(1);}
    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){
        ItemStack stack=player.getHeldItem(hand);RayTraceResult hit=rayTrace(world,player,true);
        if(hit==null||hit.typeOfHit!=RayTraceResult.Type.BLOCK)return new ActionResult<>(EnumActionResult.PASS,stack);
        Vec3d eyes=player.getPositionEyes(1),view=player.getLook(1);
        for(Entity e:world.getEntitiesWithinAABBExcludingEntity(player,player.getEntityBoundingBox().expand(view.x*5,view.y*5,view.z*5).grow(1)))if(e.canBeCollidedWith()&&e.getEntityBoundingBox().grow(e.getCollisionBorderSize()).contains(eyes))return new ActionResult<>(EnumActionResult.PASS,stack);
        if(!player.canPlayerEdit(hit.getBlockPos(),hit.sideHit,stack))return new ActionResult<>(EnumActionResult.FAIL,stack);
        DadBoat boat=chest?new DadChestBoat(world):new DadBoat(world);boat.wood(wood);boat.setLocationAndAngles(hit.hitVec.x,hit.hitVec.y,hit.hitVec.z,player.rotationYaw,0);
        if(!world.getCollisionBoxes(boat,boat.getEntityBoundingBox().shrink(.1)).isEmpty())return new ActionResult<>(EnumActionResult.FAIL,stack);
        if(!world.isRemote){if(!world.spawnEntity(boat))return new ActionResult<>(EnumActionResult.FAIL,stack);if(!player.capabilities.isCreativeMode)stack.shrink(1);}
        player.addStat(StatList.getObjectUseStats(this));return new ActionResult<>(EnumActionResult.SUCCESS,stack);
    }
}
