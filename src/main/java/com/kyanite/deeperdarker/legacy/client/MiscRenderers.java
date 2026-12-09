package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.Content;
import com.kyanite.deeperdarker.legacy.entity.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import xy177.farmersfuturedelight.client.model.ModelFutureBoat;

final class MiscRenderers {
    static final class Boat extends RenderBoat {
        Boat(RenderManager manager,boolean chest){super(manager);modelBoat=new ModelFutureBoat(false,chest);}
        @Override protected ResourceLocation getEntityTexture(EntityBoat boat){DadBoat b=(DadBoat)boat;return Content.id("textures/entity/"+(b.hasChest()?"chest_boat/":"boat/")+b.wood()+".png");}
    }
    static final class Shard extends Render<IcicleShard> {
        Shard(RenderManager manager){super(manager);}
        @Override protected ResourceLocation getEntityTexture(IcicleShard e){return Content.id("textures/entity/icicle_shard.png");}
        @Override public void doRender(IcicleShard e,double x,double y,double z,float yaw,float partial){
            bindEntityTexture(e);GlStateManager.pushMatrix();GlStateManager.translate(x,y,z);GlStateManager.rotate(180-renderManager.playerViewY,0,1,0);GlStateManager.rotate(-renderManager.playerViewX,1,0,0);GlStateManager.color(1,1,1,1);
            GlStateManager.enableBlend();GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            BufferBuilder b=Tessellator.getInstance().getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_NORMAL);
            b.pos(-.5,-.5,0).tex(0,1).normal(0,0,1).endVertex();b.pos(.5,-.5,0).tex(1,1).normal(0,0,1).endVertex();b.pos(.5,.5,0).tex(1,0).normal(0,0,1).endVertex();b.pos(-.5,.5,0).tex(0,0).normal(0,0,1).endVertex();
            Tessellator.getInstance().draw();GlStateManager.disableBlend();GlStateManager.popMatrix();super.doRender(e,x,y,z,yaw,partial);
        }
    }
}
