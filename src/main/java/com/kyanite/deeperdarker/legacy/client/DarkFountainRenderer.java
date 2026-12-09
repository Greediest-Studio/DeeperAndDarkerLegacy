package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.*;
import org.lwjgl.opengl.GL11;

/** Rotating two-pixel core and camera-facing halo from the source textures. */
final class DarkFountainRenderer extends TileEntitySpecialRenderer<DarkFountain.Fountain> {
    private static final ResourceLocation BEAM=Content.id("textures/entity/dark_fountain/beam.png"),HALO=Content.id("textures/entity/dark_fountain/beam_light.png");
    @Override public boolean isGlobalRenderer(DarkFountain.Fountain tile){return tile.ticks()>0;}
    @Override public void render(DarkFountain.Fountain tile,double x,double y,double z,float partial,int destroy,float alpha){
        if(tile.getWorld()==null||tile.ticks()<=0)return;
        Entity camera=Minecraft.getMinecraft().getRenderViewEntity();if(camera==null)return;
        BlockPos pos=tile.getPos();double cameraX=camera.prevPosX+(camera.posX-camera.prevPosX)*partial,cameraZ=camera.prevPosZ+(camera.posZ-camera.prevPosZ)*partial;
        if((cameraX-pos.getX()-.5)*(cameraX-pos.getX()-.5)+(cameraZ-pos.getZ()-.5)*(cameraZ-pos.getZ()-.5)>256)return;
        float fade=MathHelper.clamp((tile.previousTicks()+(tile.ticks()-tile.previousTicks())*partial)/10F,0,1)*alpha;
        float age=tile.getWorld().getTotalWorldTime()%360+partial;
        double angle=Math.toRadians(age-45),facing=Math.atan2(pos.getX()+.5-cameraX,pos.getZ()+.5-cameraZ);
        double width=(2.25+Math.sin(Math.toRadians(age*8))*.25)/16D;
        GlStateManager.pushMatrix();GlStateManager.translate(x+.5,y,z+.5);
        GlStateManager.disableLighting();GlStateManager.disableCull();GlStateManager.enableBlend();GlStateManager.depthMask(false);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1,1,1,1);
        try {
            BufferBuilder buffer=Tessellator.getInstance().getBuffer();
            bindTexture(BEAM);buffer.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_LMAP_COLOR);
            for(int offset=-tile.down();offset<=tile.up();offset++){
                int light=tile.getWorld().getCombinedLight(pos.up(offset),0);
                for(int face=0;face<4;face++){
                    double a=angle+face*Math.PI/2,c=a+Math.PI/2,radius=Math.sqrt(2)/16;
                    quad(buffer,Math.cos(a)*radius,Math.sin(a)*radius,Math.cos(c)*radius,Math.sin(c)*radius,offset,face*2/32D,(face+1)*2/32D,light,fade);
                }
            }
            Tessellator.getInstance().draw();
            bindTexture(HALO);buffer.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_LMAP_COLOR);
            double dx=Math.cos(facing)*width,dz=-Math.sin(facing)*width;
            for(int offset=-tile.down();offset<=tile.up();offset++)quad(buffer,-dx,-dz,dx,dz,offset,0,2/32D,tile.getWorld().getCombinedLight(pos.up(offset),0),fade);
            Tessellator.getInstance().draw();
        }finally{
            GlStateManager.depthMask(true);GlStateManager.disableBlend();GlStateManager.enableCull();GlStateManager.enableLighting();GlStateManager.color(1,1,1,1);GlStateManager.popMatrix();
        }
    }
    private static void quad(BufferBuilder b,double ax,double az,double bx,double bz,int y,double u0,double u1,int light,float alpha){
        vertex(b,ax,y,az,u0,.5,light,alpha);vertex(b,bx,y,bz,u1,.5,light,alpha);
        vertex(b,bx,y+1,bz,u1,0,light,alpha);vertex(b,ax,y+1,az,u0,0,light,alpha);
    }
    private static void vertex(BufferBuilder b,double x,double y,double z,double u,double v,int light,float alpha){b.pos(x,y,z).tex(u,v).lightmap(light&65535,light>>>16).color(1F,1F,1F,alpha).endVertex();}
}
