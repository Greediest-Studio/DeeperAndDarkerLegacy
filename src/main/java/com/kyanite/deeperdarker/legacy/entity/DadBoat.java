package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.world.World;
import xy177.farmersfuturedelight.common.entity.EntityFutureBoat;

/** Reuses FFD's modern boat physics, keeping D&D wood IDs outside the vanilla enum. */
public class DadBoat extends EntityFutureBoat {
    private static final DataParameter<String> WOOD_TYPE=EntityDataManager.createKey(DadBoat.class,DataSerializers.STRING);
    public DadBoat(World world){super(world);}
    @Override protected void entityInit(){super.entityInit();dataManager.register(WOOD_TYPE,"echo");}
    public String wood(){return dataManager.get(WOOD_TYPE);}
    public void wood(String name){dataManager.set(WOOD_TYPE,name.equals("bloom")||name.equals("sculk_spruce")?name:"echo");}
    @Override public Item getItemBoat(){return Content.item(wood()+(hasChest()?"_chest_boat":"_boat"));}
    @Override protected void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setString("DadWood",wood());}
    @Override protected void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);wood(n.getString("DadWood"));}
}
