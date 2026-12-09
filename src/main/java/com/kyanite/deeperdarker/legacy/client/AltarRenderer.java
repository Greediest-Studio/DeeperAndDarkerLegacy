package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.SculkAltar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;

final class AltarRenderer extends TileEntitySpecialRenderer<SculkAltar.Storage> {
    @Override public void render(SculkAltar.Storage tile,double x,double y,double z,float partial,int destroy,float alpha){
        float angle=(tile.getWorld().getTotalWorldTime()%360)+partial;
        for(int i=0;i<tile.items.size();i++){
            ItemStack item=tile.items.get(i);if(item.isEmpty())continue;double a=Math.toRadians(angle+i*36);
            GlStateManager.pushMatrix();GlStateManager.translate(x+.5-Math.cos(a)*.28,y+.85,z+.5+Math.sin(a)*.28);GlStateManager.scale(.35,.35,.35);GlStateManager.rotate(angle*10,0,1,0);GlStateManager.color(1,1,1,1);
            Minecraft.getMinecraft().getRenderItem().renderItem(item,ItemCameraTransforms.TransformType.GROUND);GlStateManager.popMatrix();
        }
    }
}
