package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.block.BlockChest;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.*;

/** Modern chest halves use separate 64x64 UV sheets, including the double chest. */
public final class DeadChestRenderer extends TileEntitySpecialRenderer<DeadMansChest.Storage> {
    private final Model[] models={new Model(0),new Model(1),new Model(2)};
    @Override public void render(DeadMansChest.Storage tile,double x,double y,double z,float partial,int destroy,float alpha){
        EnumFacing facing=EnumFacing.SOUTH;TileEntityChest neighbor=null;int kind=0;
        if(tile.hasWorld()){
            facing=tile.getWorld().getBlockState(tile.getPos()).getValue(BlockChest.FACING);tile.checkForAdjacentChests();
            net.minecraft.tileentity.TileEntity right=tile.getWorld().getTileEntity(tile.getPos().offset(facing.rotateY()));
            net.minecraft.tileentity.TileEntity left=tile.getWorld().getTileEntity(tile.getPos().offset(facing.rotateYCCW()));
            if(right instanceof DeadMansChest.Storage){kind=1;neighbor=(TileEntityChest)right;}
            else if(left instanceof DeadMansChest.Storage){kind=2;neighbor=(TileEntityChest)left;}
        }
        float open=tile.prevLidAngle+(tile.lidAngle-tile.prevLidAngle)*partial;
        if(neighbor!=null)open=Math.max(open,neighbor.prevLidAngle+(neighbor.lidAngle-neighbor.prevLidAngle)*partial);
        open=1-(1-open)*(1-open)*(1-open);
        GlStateManager.pushMatrix();
        try{
            GlStateManager.color(1,1,1,alpha);GlStateManager.enableRescaleNormal();
            GlStateManager.translate(x+.5,y,z+.5);GlStateManager.rotate(-facing.getHorizontalAngle(),0,1,0);GlStateManager.translate(-.5,0,-.5);
            bindTexture(Content.id("textures/entity/chest/dead_mans_chest_normal"+(kind==1?"_left":kind==2?"_right":"")+".png"));
            Model model=models[kind];model.lid.rotateAngleX=model.lock.rotateAngleX=-open*((float)Math.PI/2);model.base.render(1F/16);model.lid.render(1F/16);model.lock.render(1F/16);
        }finally{GlStateManager.disableRescaleNormal();GlStateManager.popMatrix();}
    }
    private static final class Model extends ModelBase {
        final ModelRenderer base,lid,lock;
        Model(int half){
            textureWidth=textureHeight=64;int x=half==1?0:1,w=half==0?14:15;
            base=new ModelRenderer(this,0,19);base.addBox(x,0,1,w,10,14);
            lid=new ModelRenderer(this,0,0);lid.addBox(x,0,0,w,5,14);lid.setRotationPoint(0,9,1);
            lock=new ModelRenderer(this,0,0);lock.addBox(half==0?7:half==1?0:15,-2,-1,half==0?2:1,4,1);lock.setRotationPoint(0,9,1);
        }
    }
}
