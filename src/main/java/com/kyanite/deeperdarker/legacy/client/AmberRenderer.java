package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.Amber;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class AmberRenderer extends TileEntitySpecialRenderer<Amber.Contents> {
    private final java.util.Map<Amber.Contents,Entity> entities=new java.util.WeakHashMap<>();
    @Override public void render(Amber.Contents tile,double x,double y,double z,float partial,int damage,float alpha){
        if(tile.content==null)return;
        GlStateManager.pushMatrix();
        try{
            GlStateManager.translate(x+.5,y+.5,z+.5);GlStateManager.rotate(tile.content.getFloat("rotation"),0,1,0);
            if(tile.content.getString("type").equals("deeperdarker:item_stack")){
                GlStateManager.scale(.65,.65,.65);Minecraft.getMinecraft().getRenderItem().renderItem(new ItemStack(tile.content.getCompoundTag("stack")),ItemCameraTransforms.TransformType.FIXED);
            }else{
                ResourceLocation id=new ResourceLocation(tile.content.getString("entity_type"));Entity entity=entities.get(tile);
                if(entity==null||!id.equals(EntityList.getKey(entity))){entity=EntityList.createEntityByIDFromName(id,tile.getWorld());if(entity!=null)entities.put(tile,entity);}
                if(entity!=null){float scale=.75F/Math.max(entity.height,entity.width);GlStateManager.scale(scale,scale,scale);Minecraft.getMinecraft().getRenderManager().renderEntity(entity,0,-entity.height*.5,0,0,partial,false);}
            }
        }finally{GlStateManager.popMatrix();GlStateManager.color(1,1,1,1);}
    }
}
