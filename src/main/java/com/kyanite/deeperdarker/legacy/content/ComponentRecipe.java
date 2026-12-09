package com.kyanite.deeperdarker.legacy.content;

import java.util.*;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.*;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/** NBT-preserving custom transformations. Inputs must occupy exactly the required slots. */
final class ComponentRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    private final String kind;
    ComponentRecipe(String kind){this.kind=kind;}
    private ItemStack craft(InventoryCrafting inventory){
        List<ItemStack> inputs=new ArrayList<>();for(int i=0;i<inventory.getSizeInventory();i++)if(!inventory.getStackInSlot(i).isEmpty())inputs.add(inventory.getStackInSlot(i));
        if(kind.equals("smoothcrystallizedamber")){
            if(inputs.size()!=1||inputs.get(0).getItem()!=Content.item("crystallized_amber"))return ItemStack.EMPTY;
            ItemStack output=new ItemStack(Content.item("smooth_crystallized_amber"));if(inputs.get(0).hasTagCompound())output.setTagCompound(inputs.get(0).getTagCompound().copy());return output;
        }
        if(inputs.size()!=2)return ItemStack.EMPTY;
        for(int order=0;order<2;order++){
            ItemStack a=inputs.get(order),b=inputs.get(1-order);String id=a.getItem().getRegistryName().toString();
            ItemStack output=a.copy();output.setCount(1);NBTTagCompound tag=output.hasTagCompound()?output.getTagCompound():new NBTTagCompound();
            boolean matched=false;
            switch(kind){
                case "acidresistantitem":matched=b.getItem()==Content.item("fizz")&&!tag.getBoolean("deeperdarker:acid_resistant")&&!LegacyRecipes.isInTag(a,"deeperdarker:acid_resistant");if(matched)tag.setBoolean("deeperdarker:acid_resistant",true);break;
                case "addhorns":case "removehorns":matched=(a.getItem()==Content.item("warden_helmet")||a.getItem()==Content.item("guardian_helmet"))&&b.getItem()==(kind.equals("addhorns")?ModernRegistry.stack("minecraft:sculk",1).getItem():Items.SHEARS);if(matched)tag.setBoolean("deeperdarker:has_horns",kind.equals("addhorns"));break;
                case "augmentshield":matched=a.getItem()==Items.SHIELD&&b.getItem()==Content.item("shield_augment");if(matched)tag.setBoolean("deeperdarker:augmented",true);break;
                case "addcrystallizedamberitem":matched=(a.getItem()==Content.item("crystallized_amber")||a.getItem()==Content.item("smooth_crystallized_amber"))&&!tag.getCompoundTag("BlockEntityTag").hasKey("content");
                    if(matched){
                        NBTTagCompound block=tag.getCompoundTag("BlockEntityTag"),content=new NBTTagCompound();
                        net.minecraft.util.ResourceLocation egg=b.getItem() instanceof SpawnEgg?((SpawnEgg)b.getItem()).entityId:b.getItem() instanceof ItemMonsterPlacer?ItemMonsterPlacer.getNamedIdFrom(b):null;
                        content.setString("type",egg==null?"deeperdarker:item_stack":"deeperdarker:entity");
                        content.setFloat("rotation",0);
                        if(egg==null){ItemStack contained=b.copy();contained.setCount(1);content.setTag("stack",contained.writeToNBT(new NBTTagCompound()));}
                        else content.setString("entity_type",egg.toString());
                        block.setTag("content",content);tag.setTag("BlockEntityTag",block);
                    }break;
                case "sculktransmitterdye":matched=id.startsWith("deeperdarker:")&&id.endsWith("sculk_transmitter")&&b.getItem()==Items.DYE;
                    if(matched){Item item=Content.item(EnumDyeColor.byDyeDamage(b.getMetadata()).getName()+"_sculk_transmitter");matched=item!=a.getItem();output=new ItemStack(item);}break;
                default:throw new IllegalStateException("Unknown component recipe "+kind);
            }
            if(matched){if(!tag.isEmpty())output.setTagCompound(tag);return output;}
        }
        return ItemStack.EMPTY;
    }
    @Override public boolean matches(InventoryCrafting inv,World world){return !craft(inv).isEmpty();}
    @Override public ItemStack getCraftingResult(InventoryCrafting inv){return craft(inv);}
    @Override public boolean canFit(int width,int height){return width*height>=(kind.equals("smoothcrystallizedamber")?1:2);}
    @Override public ItemStack getRecipeOutput(){return ItemStack.EMPTY;}
    @Override public boolean isDynamic(){return true;}
    @Override public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv){return net.minecraftforge.common.ForgeHooks.defaultRecipeGetRemainingItems(inv);}
}
