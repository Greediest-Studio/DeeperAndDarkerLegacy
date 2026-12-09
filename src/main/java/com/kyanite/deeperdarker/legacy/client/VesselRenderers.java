package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.Content;
import com.kyanite.deeperdarker.legacy.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.*;
import org.lwjgl.opengl.GL11;

final class VesselRenderers {
    static final class Vessel extends EntityRenderers.Living<OvercastVessel> {
        Vessel(RenderManager manager){
            super(manager,"OvercastVesselModel","overcast_vessel/overcast_vessel",1);
            addLayer(new LayerRenderer<OvercastVessel>(){
                @Override public void doRenderLayer(OvercastVessel e,float swing,float amount,float partial,float age,float yaw,float pitch,float scale){
                    bindTexture(Content.id("textures/entity/overcast_vessel/overcast_vessel_crack.png"));
                    GlStateManager.disableCull();
                    for(EnumFacing side:EnumFacing.values())if(e.cracked(side)){
                        GlStateManager.pushMatrix();
                        // Living render coordinates have inverted X/Y; the cube is centered at model origin.
                        switch(side){
                            case NORTH:GlStateManager.rotate(180,0,1,0);break;
                            case EAST:GlStateManager.rotate(-90,0,1,0);break;
                            case WEST:GlStateManager.rotate(90,0,1,0);break;
                            case UP:GlStateManager.rotate(90,1,0,0);break;
                            case DOWN:GlStateManager.rotate(-90,1,0,0);break;
                            default:break;
                        }
                        BufferBuilder b=Tessellator.getInstance().getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_NORMAL);
                        b.pos(-1.5,-1.5,1.501).tex(0,0).normal(0,0,1).endVertex();b.pos(-1.5,1.5,1.501).tex(0,1).normal(0,0,1).endVertex();
                        b.pos(1.5,1.5,1.501).tex(1,1).normal(0,0,1).endVertex();b.pos(1.5,-1.5,1.501).tex(1,0).normal(0,0,1).endVertex();
                        Tessellator.getInstance().draw();GlStateManager.popMatrix();
                    }
                    GlStateManager.enableCull();
                }
                @Override public boolean shouldCombineTextures(){return false;}
            });
        }
        @Override protected ResourceLocation getEntityTexture(OvercastVessel e){return Content.id("textures/entity/overcast_vessel/overcast_vessel"+(e.asleep()?"_sleeping":"")+".png");}
        @Override protected void applyRotations(OvercastVessel e,float age,float yaw,float partial){}
    }
    static final class ItemDisplay extends Render<OvercastVesselItem> {
        ItemDisplay(RenderManager manager){super(manager);}
        @Override protected ResourceLocation getEntityTexture(OvercastVesselItem e){return TextureMap.LOCATION_BLOCKS_TEXTURE;}
        @Override public void doRender(OvercastVesselItem e,double x,double y,double z,float yaw,float partial){
            GlStateManager.pushMatrix();GlStateManager.translate(x,y+.25,z);GlStateManager.rotate(180-renderManager.playerViewY,0,1,0);GlStateManager.rotate(-renderManager.playerViewX,1,0,0);
            GlStateManager.enableRescaleNormal();GlStateManager.color(1,1,1,1);
            Minecraft.getMinecraft().getRenderItem().renderItem(e.stack(),ItemCameraTransforms.TransformType.GROUND);
            GlStateManager.disableRescaleNormal();GlStateManager.popMatrix();super.doRender(e,x,y,z,yaw,partial);
        }
    }
}
