package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.content.Content;
import com.kyanite.deeperdarker.legacy.entity.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

final class EntityRenderers {
    static void register(){
        RenderingRegistry.registerEntityRenderingHandler(DadBoat.class,m->new MiscRenderers.Boat(m,false));
        RenderingRegistry.registerEntityRenderingHandler(DadChestBoat.class,m->new MiscRenderers.Boat(m,true));
        RenderingRegistry.registerEntityRenderingHandler(IcicleShard.class,MiscRenderers.Shard::new);
        RenderingRegistry.registerEntityRenderingHandler(SculkLeech.class,m->new Living<SculkLeech>(m,"SculkLeechModel","sculk_leech",.4F));
        RenderingRegistry.registerEntityRenderingHandler(SculkCentipede.class,m->new Living<SculkCentipede>(m,"SculkCentipedeModel","sculk_centipede",.6F));
        RenderingRegistry.registerEntityRenderingHandler(SculkSnapper.class,m->new Living<SculkSnapper>(m,"SculkSnapperModel","sculk_snapper",.5F));
        RenderingRegistry.registerEntityRenderingHandler(Sludge.class,SludgeRender::new);
        RenderingRegistry.registerEntityRenderingHandler(Bubblox.class,BubbleRender::new);
        RenderingRegistry.registerEntityRenderingHandler(AnglerFish.class,FishRender::new);
        RenderingRegistry.registerEntityRenderingHandler(Shattered.class,m->new Living<Shattered>(m,"ShatteredModel","shattered",.5F));
        RenderingRegistry.registerEntityRenderingHandler(OvercastPot.class,m->new Living<OvercastPot>(m,"PotModel","overcast_pot/pot",.5F));
        RenderingRegistry.registerEntityRenderingHandler(OvercastPot.Potty.class,m->new Living<OvercastPot.Potty>(m,"PottyModel","overcast_pot/potty",.5F));
        RenderingRegistry.registerEntityRenderingHandler(OvercastPot.Potter.class,m->new Living<OvercastPot.Potter>(m,"PotterModel","overcast_pot/potter",.6F));
        RenderingRegistry.registerEntityRenderingHandler(AcidSprite.class,m->new Living<AcidSprite>(m,"AcidSpriteModel","acid_sprite",.3F));
        RenderingRegistry.registerEntityRenderingHandler(Stalker.class,m->new Living<Stalker>(m,"StalkerModel","stalker",.7F));
        RenderingRegistry.registerEntityRenderingHandler(ShriekWorm.class,m->new Living<ShriekWorm>(m,"ShriekWormModel","shriek_worm",.5F));
        RenderingRegistry.registerEntityRenderingHandler(Overcaster.class,RenderIllusionIllager::new);
        RenderingRegistry.registerEntityRenderingHandler(Floater.class,m->new Living<Floater>(m,"FloaterModel","floater/floater",0){
            @Override protected ResourceLocation getEntityTexture(Floater f){return Content.id("textures/entity/floater/"+(f.isSpecial()?"special_floater":"floater")+".png");}
        });
        RenderingRegistry.registerEntityRenderingHandler(SculkMillipede.class,m->new Living<SculkMillipede>(m,"SculkMillipedeModel","sculk_millipede/sculk_millipede_head",0){
            @Override protected ResourceLocation getEntityTexture(SculkMillipede f){return Content.id("textures/entity/sculk_millipede/sculk_millipede_"+(f.isBody()?"body":"head")+".png");}
        });
        RenderingRegistry.registerEntityRenderingHandler(CrystalProjectile.class,CrystalRender::new);
        RenderingRegistry.registerEntityRenderingHandler(Overseer.class,OverseerRenderers.Boss::new);
        RenderingRegistry.registerEntityRenderingHandler(OverseerCrystal.class,OverseerRenderers.Crystal::new);
        RenderingRegistry.registerEntityRenderingHandler(OverseerLaser.class,OverseerRenderers.Laser::new);
        RenderingRegistry.registerEntityRenderingHandler(OvercastVessel.class,VesselRenderers.Vessel::new);
        RenderingRegistry.registerEntityRenderingHandler(OvercastVesselItem.class,VesselRenderers.ItemDisplay::new);
        RenderingRegistry.registerEntityRenderingHandler(BloomingGolem.class,m->new Living<BloomingGolem>(m,"BloomingGolemModel","blooming_golem/blooming_golem",1){
            @Override protected ResourceLocation getEntityTexture(BloomingGolem e){return Content.id("textures/entity/blooming_golem/blooming_golem"+(e.asleep()?"_sleeping":"")+".png");}
            @Override protected void applyRotations(BloomingGolem e,float age,float yaw,float partial){}
        });
    }
    private static final class CrystalRender extends Render<CrystalProjectile> {
        final SourceModel model=new SourceModel("OverseerCrystalModel",SourceModel.firstMethod("OverseerCrystalModel"));
        CrystalRender(RenderManager manager){super(manager);}
        @Override protected ResourceLocation getEntityTexture(CrystalProjectile e){return Content.id("textures/entity/overseer/overseer_crystal.png");}
        @Override public void doRender(CrystalProjectile e,double x,double y,double z,float yaw,float partial){
            GlStateManager.pushMatrix();bindEntityTexture(e);GlStateManager.translate(x,y+e.height/2,z);GlStateManager.scale(-1,-1,1);GlStateManager.color(1,1,1,1);
            model.render(e,0,0,e.ticksExisted+partial,0,0,1/16F);GlStateManager.popMatrix();super.doRender(e,x,y,z,yaw,partial);
        }
    }
    private static final class FishRender extends Living<AnglerFish> {
        FishRender(RenderManager manager){super(manager,"AnglerFishModel","angler_fish/angler_fish",.4F);}
        @Override protected void applyRotations(AnglerFish fish,float age,float yaw,float partial){
            super.applyRotations(fish,age,yaw,partial);
            GlStateManager.rotate((fish.isInWater()?1:1.3F)*4.3F*(float)Math.sin((fish.isInWater()?1:1.7F)*.6F*age),0,1,0);
            GlStateManager.translate(0,0,-.4F);
            if(!fish.isInWater()){GlStateManager.translate(.2F,.1F,0);GlStateManager.rotate(90,0,0,1);}
        }
    }
    static class Living<T extends EntityLiving> extends RenderLiving<T> {
        final ResourceLocation texture;
        Living(RenderManager manager,String model,String texture,float shadow){this(manager,model,SourceModel.firstMethod(model),texture,shadow);}
        Living(RenderManager manager,String model,String method,String texture,float shadow){super(manager,new SourceModel(model,method),shadow);this.texture=Content.id("textures/entity/"+texture+".png");}
        @Override protected ResourceLocation getEntityTexture(T entity){return texture;}
    }
    private static final class SludgeRender extends Living<Sludge> {
        final SourceModel outer=new SourceModel("SludgeModel","createOuterBodyModel");
        SludgeRender(RenderManager manager){
            super(manager,"SludgeModel","createInnerBodyModel","sludge",.25F);
            addLayer(new LayerRenderer<Sludge>(){
                @Override public void doRenderLayer(Sludge entity,float swing,float amount,float partial,float age,float yaw,float pitch,float scale){
                    if(entity.isInvisible())return;
                    GlStateManager.color(1,1,1,1);GlStateManager.enableNormalize();GlStateManager.enableBlend();
                    GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                    outer.setModelAttributes(mainModel);outer.render(entity,swing,amount,age,yaw,pitch,scale);
                    GlStateManager.disableBlend();GlStateManager.disableNormalize();
                }
                @Override public boolean shouldCombineTextures(){return true;}
            });
        }
        @Override protected void preRenderCallback(Sludge entity,float partial){
            shadowSize=.25F*entity.getSlimeSize();GlStateManager.scale(.999F,.999F,.999F);GlStateManager.translate(0,.001F,0);
            int size=entity.getSlimeSize();float squish=(entity.prevSquishFactor+(entity.squishFactor-entity.prevSquishFactor)*partial)/(size/2F+1);
            float inv=1/(squish+1);GlStateManager.scale(inv*size,size/inv,inv*size);
        }
    }
    private static final class BubbleRender extends Render<Bubblox> {
        final SourceModel model=new SourceModel("BubbloxModel",SourceModel.firstMethod("BubbloxModel"));
        BubbleRender(RenderManager manager){super(manager);}
        @Override protected ResourceLocation getEntityTexture(Bubblox e){return Content.id("textures/entity/bubblox.png");}
        @Override public void doRender(Bubblox e,double x,double y,double z,float yaw,float partial){
            float lightX=OpenGlHelper.lastBrightnessX,lightY=OpenGlHelper.lastBrightnessY;
            GlStateManager.pushMatrix();bindEntityTexture(e);GlStateManager.translate(x,y+e.height/2,z);GlStateManager.scale(-1,-1,1);
            GlStateManager.color(1,1,1,1);GlStateManager.enableBlend();GlStateManager.enableNormalize();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,240,lightY);
            model.render(e,0,0,e.ticksExisted+partial,0,0,1/16F);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,lightX,lightY);
            GlStateManager.disableNormalize();GlStateManager.disableBlend();GlStateManager.popMatrix();super.doRender(e,x,y,z,yaw,partial);
        }
    }
}
