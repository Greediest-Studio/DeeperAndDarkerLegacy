package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.Content;
import com.kyanite.deeperdarker.legacy.entity.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;

final class OverseerRenderers {
    static final class Boss extends EntityRenderers.Living<Overseer> {
        Boss(RenderManager manager){super(manager,"OverseerModel","overseer/overseer",2);}
        @Override protected void applyRotations(Overseer e,float age,float yaw,float partial){}
        @Override public void doRender(Overseer e,double x,double y,double z,float yaw,float partial){
            float bx=OpenGlHelper.lastBrightnessX,by=OpenGlHelper.lastBrightnessY;OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,240,by);
            super.doRender(e,x,y,z,yaw,partial);OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,bx,by);
            BlockPos p=e.altar();if(p!=null){bindTexture(Content.id("textures/entity/overseer/overseer_beam.png"));beam(x,y+e.height/2,z,p.getX()+.5-e.posX,p.getY()+.5-e.posY-e.height/2,p.getZ()+.5-e.posZ,.25F,e.ticksExisted+partial);}
        }
    }
    static final class Crystal extends Render<OverseerCrystal> {
        final SourceModel model=new SourceModel("OverseerCrystalModel",SourceModel.firstMethod("OverseerCrystalModel"));
        Crystal(RenderManager manager){super(manager);}
        @Override protected ResourceLocation getEntityTexture(OverseerCrystal e){return Content.id("textures/entity/overseer/overseer_crystal.png");}
        @Override public void doRender(OverseerCrystal e,double x,double y,double z,float yaw,float partial){
            float bx=OpenGlHelper.lastBrightnessX,by=OpenGlHelper.lastBrightnessY;OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,240,by);
            bindEntityTexture(e);GlStateManager.pushMatrix();GlStateManager.translate(x,y+e.height/2,z);GlStateManager.scale(-1,-1,1);GlStateManager.color(1,1,1,1);model.render(e,0,0,e.ticksExisted+partial,0,0,1/16F);GlStateManager.popMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,bx,by);
            Overseer owner=e.owner();if(owner!=null){bindTexture(Content.id("textures/entity/overseer/overseer_beam.png"));beam(x,y+.25,z,owner.posX-e.posX,owner.posY+owner.height/2-e.posY-.25,owner.posZ-e.posZ,.06F,e.ticksExisted+partial);}
            super.doRender(e,x,y,z,yaw,partial);
        }
    }
    static final class Laser extends Render<OverseerLaser> {
        Laser(RenderManager manager){super(manager);}
        @Override protected ResourceLocation getEntityTexture(OverseerLaser e){return Content.id("textures/entity/dark_fountain/beam.png");}
        @Override public void doRender(OverseerLaser e,double x,double y,double z,float yaw,float partial){
            bindEntityTexture(e);beam(x,y-128,z,0,257,0,.0625F*e.scale(),e.ticksExisted+partial);
            super.doRender(e,x,y,z,yaw,partial);
        }
    }
    private static void beam(double x,double y,double z,double dx,double dy,double dz,float radius,float age){
        double length=Math.sqrt(dx*dx+dy*dy+dz*dz);if(length<.001)return;
        GlStateManager.pushMatrix();GlStateManager.translate(x,y,z);GlStateManager.rotate((float)Math.toDegrees(Math.atan2(dx,dz)),0,1,0);GlStateManager.rotate((float)-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))),1,0,0);
        GlStateManager.disableLighting();GlStateManager.disableCull();GlStateManager.enableBlend();GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);GlStateManager.color(1,1,1,1);
        BufferBuilder b=Tessellator.getInstance().getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX);
        for(int i=0;i<8;i++){double a=i*Math.PI/4,c=(i+1)*Math.PI/4;double ax=Math.sin(a)*radius,ay=Math.cos(a)*radius,cx=Math.sin(c)*radius,cy=Math.cos(c)*radius;float v=-age*.01F;
            b.pos(ax,ay,0).tex(i/8F,v).endVertex();b.pos(ax,ay,length).tex(i/8F,v+length).endVertex();b.pos(cx,cy,length).tex((i+1)/8F,v+length).endVertex();b.pos(cx,cy,0).tex((i+1)/8F,v).endVertex();
        }
        Tessellator.getInstance().draw();GlStateManager.disableBlend();GlStateManager.enableCull();GlStateManager.enableLighting();GlStateManager.popMatrix();
    }
}
