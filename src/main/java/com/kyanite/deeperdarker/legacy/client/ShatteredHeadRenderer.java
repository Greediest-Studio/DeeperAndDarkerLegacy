package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;

public final class ShatteredHeadRenderer extends TileEntitySpecialRenderer<ShatteredHead.HeadTile> {
    private final SourceModel model=new SourceModel("ShatteredHeadModel","createHeadModel");
    public static void register(){
        ShatteredHeadRenderer renderer=new ShatteredHeadRenderer();
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(ShatteredHead.HeadTile.class,renderer);
        Content.item("shattered_head").setTileEntityItemStackRenderer(new TileEntityItemStackRenderer(){
            @Override public void renderByItem(ItemStack stack,float partial){renderer.draw(.5,0,.5,180);}
        });
    }
    @Override public void render(ShatteredHead.HeadTile tile,double x,double y,double z,float partial,int destroy,float alpha){
        IBlockState state=tile.getWorld().getBlockState(tile.getPos());double px=x+.5,py=y,pz=z+.5;float angle=0;
        if(state.getPropertyKeys().contains(ShatteredHead.ROTATION))angle=state.getValue(ShatteredHead.ROTATION)*22.5F;
        else if(state.getPropertyKeys().contains(ShatteredHead.FACING)){
            EnumFacing facing=state.getValue(ShatteredHead.FACING);angle=facing.getHorizontalAngle();px-=facing.getXOffset()*.25;pz-=facing.getZOffset()*.25;py+=.25;
        }
        draw(px,py,pz,angle);
    }
    private void draw(double x,double y,double z,float angle){
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(Content.id("textures/entity/shattered.png"));
        GlStateManager.pushMatrix();GlStateManager.translate(x,y,z);GlStateManager.scale(-1,-1,1);GlStateManager.rotate(angle,0,1,0);
        GlStateManager.enableNormalize();GlStateManager.color(1,1,1,1);model.render(null,0,0,0,0,0,1/16F);GlStateManager.disableNormalize();GlStateManager.popMatrix();
    }
}
