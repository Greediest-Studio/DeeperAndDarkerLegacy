package com.kyanite.deeperdarker.legacy.content;

import java.util.*;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.*;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class DeadMansChest extends BlockChest {
    public DeadMansChest(){super(Type.BASIC);}
    @Override public TileEntity createNewTileEntity(World world,int meta){return new Storage();}
    @Override public void onBlockPlacedBy(World world,BlockPos pos,IBlockState state,EntityLivingBase placer,ItemStack stack){super.onBlockPlacedBy(world,pos,state,placer,stack);TileEntity tile=world.getTileEntity(pos);if(tile instanceof Storage)((Storage)tile).opened=true;}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void expired(ItemExpireEvent event){
        if(event.isCanceled()||event.getEntityItem().world.isRemote)return;
        ItemStack stack=event.getEntityItem().getItem();if(stack.isEmpty()||LegacyRecipes.isInTag(stack,"deeperdarker:clutter_items"))return;
        Saved data=Saved.get(event.getEntityItem().world);data.add(stack.copy());
    }
    public static final class Storage extends TileEntityChest {
        private boolean opened=true;
        @Override public String getName(){return hasCustomName()?super.getName():"deeperdarker.container.dead_mans_chest";}
        @Override public void readFromNBT(NBTTagCompound tag){super.readFromNBT(tag);opened=tag.getBoolean("has_been_opened");}
        @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){super.writeToNBT(tag);tag.setBoolean("has_been_opened",opened);return tag;}
        @Override public void fillWithLoot(EntityPlayer player){
            if(!opened&&world!=null&&!world.isRemote){
                opened=true;Saved saved=Saved.get(world);saved.stacks.removeIf(ItemStack::isEmpty);
                List<Integer> slots=new ArrayList<>();for(int i=0;i<getSizeInventory();i++)if(getStackInSlot(i).isEmpty())slots.add(i);Collections.shuffle(slots,world.rand);
                List<ItemStack> choices=new ArrayList<>(saved.stacks);Collections.shuffle(choices,world.rand);choices.sort((a,b)->b.getRarity().compareTo(a.getRarity()));
                int count=Math.min(slots.size(),Math.min(choices.size(),13+world.rand.nextInt(11)));
                for(int i=0;i<count;i++){ItemStack item=choices.get(i);saved.stacks.remove(item);item.getOrCreateSubCompound("deeperdarker").setBoolean("reinvoked",true);setInventorySlotContents(slots.get(i),item);}
                saved.markDirty();markDirty();
            }
            super.fillWithLoot(player);
        }
    }
    public static final class Saved extends WorldSavedData {
        private static final String NAME="deeperdarker_dead_mans_chest";
        final List<ItemStack> stacks=new ArrayList<>();
        public Saved(){super(NAME);}public Saved(String name){super(name);}
        public static Saved get(World world){WorldServer overworld=world.getMinecraftServer().getWorld(0);Saved data=(Saved)overworld.getMapStorage().getOrLoadData(Saved.class,NAME);if(data==null){data=new Saved();overworld.getMapStorage().setData(NAME,data);}return data;}
        public void add(ItemStack item){
            if(item.isStackable())for(ItemStack previous:stacks)if(ItemStack.areItemsEqual(previous,item)&&ItemStack.areItemStackTagsEqual(previous,item)){
                int amount=Math.min(item.getCount(),previous.getMaxStackSize()-previous.getCount());previous.grow(amount);item.shrink(amount);if(item.isEmpty())break;
            }
            if(!item.isEmpty())stacks.add(item);markDirty();
        }
        @Override public void readFromNBT(NBTTagCompound n){stacks.clear();NBTTagList list=n.getTagList("stacks",10);for(int i=0;i<list.tagCount();i++){ItemStack item=new ItemStack(list.getCompoundTagAt(i));if(!item.isEmpty())stacks.add(item);}}
        @Override public NBTTagCompound writeToNBT(NBTTagCompound n){NBTTagList list=new NBTTagList();for(ItemStack item:stacks)if(!item.isEmpty())list.appendTag(item.writeToNBT(new NBTTagCompound()));n.setTag("stacks",list);return n;}
    }
}
