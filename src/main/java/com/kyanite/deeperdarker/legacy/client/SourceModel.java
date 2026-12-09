package com.kyanite.deeperdarker.legacy.client;

import com.google.gson.*;
import java.util.*;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.*;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;
import com.kyanite.deeperdarker.legacy.content.SourceData;
import com.kyanite.deeperdarker.legacy.entity.*;

/** Baked source mesh and keyframes, keeping local pivots, fractional cubes and UVs. */
public final class SourceModel extends ModelBase {
    private static final JsonObject MESHES=SourceData.read("meshes.json"),ANIMATIONS=SourceData.read("animations.json");
    private final Map<String,Bone> bones=new LinkedHashMap<>();
    private final List<Bone> roots=new ArrayList<>();
    private final JsonObject animations;
    private final String model;
    public SourceModel(String model,String method){
        this.model=model;
        JsonObject mesh=MESHES.getAsJsonObject(model).getAsJsonObject(method);
        textureWidth=mesh.getAsJsonArray("texture_size").get(0).getAsInt();textureHeight=mesh.getAsJsonArray("texture_size").get(1).getAsInt();
        for(JsonElement e:mesh.getAsJsonArray("bones")){JsonObject b=e.getAsJsonObject();bones.put(b.get("name").getAsString(),new Bone(b,textureWidth,textureHeight));}
        for(Bone bone:bones.values()){if(bone.parent.equals("$mesh"))roots.add(bone);else {Bone parent=bones.get(bone.parent);if(parent==null)throw new IllegalStateException("Missing model parent "+bone.parent);parent.children.add(bone);}}
        JsonObject anim=ANIMATIONS.getAsJsonObject(model.replace("Model","Animation"));animations=anim==null?new JsonObject():anim;
    }
    public static String firstMethod(String model){return MESHES.getAsJsonObject(model).entrySet().iterator().next().getKey();}
    @Override public void render(Entity e,float limbSwing,float amount,float age,float yaw,float pitch,float scale){
        setRotationAngles(limbSwing,amount,age,yaw,pitch,scale,e);
        for(Bone b:roots)b.render(scale);
    }
    @Override public void setRotationAngles(float swing,float amount,float age,float yaw,float pitch,float scale,Entity entity){
        for(Bone b:bones.values())b.reset();
        if(entity instanceof Overseer){
            Bone cube=bones.get("cube"),eye=bones.get("eye");float angle=age*(float)Math.PI/180;cube.r[0]=angle*.75F;cube.r[1]=angle;
            Entity camera=net.minecraft.client.Minecraft.getMinecraft().getRenderViewEntity();if(camera!=null){eye.r[1]=camera.rotationYaw*(float)Math.PI/180;eye.r[0]=-camera.rotationPitch*(float)Math.PI/180;}return;
        }
        if(entity instanceof OverseerCrystal){Bone crystal=bones.get("crystal");if(crystal!=null)crystal.r[1]=age*(float)Math.PI/360;return;}
        if(entity instanceof CrystalProjectile){Bone crystal=bones.get("crystal");if(crystal!=null){crystal.r[0]=entity.rotationYaw*(float)Math.PI/180;crystal.r[1]=entity.rotationPitch*(float)Math.PI/180;}return;}
        if(entity instanceof Bubblox){int size=((Bubblox)entity).getBubbleSize();bones.get("small").visible=size==0;bones.get("medium").visible=size==1;bones.get("large").visible=size==2;return;}
        if(entity instanceof Floater){Bone cube=bones.get("cube");if(cube!=null){cube.r[1]=yaw*(float)Math.PI/180;cube.r[0]=pitch*(float)Math.PI/180;}return;}
        if(entity instanceof AnglerFish){Bone body=bones.get("body");if(body!=null)body.r[1]=-(entity.isInWater()?1:1.3F)*.25F*(float)Math.sin((entity.isInWater()?1:1.7F)*.6F*age);}
        if(entity instanceof ShriekWorm&&((ShriekWorm)entity).asleep()){animate("DESCEND",1,1);return;}
        if(model.equals("PottyModel")){
            float a=MathHelper.cos(swing*.6662F)*1.4F*amount,b=MathHelper.cos(swing*.6662F+(float)Math.PI)*1.4F*amount;
            bones.get("right_back_leg").r[0]=a;bones.get("left_back_leg").r[0]=b;
            bones.get("right_front_leg").r[0]=b;bones.get("left_front_leg").r[0]=a;
        }
        Bone head=bones.get("head");if(head!=null&&!model.equals("SculkLeechModel")){head.r[1]=MathHelper.clamp(yaw,-30,30)*(float)Math.PI/180;head.r[0]=MathHelper.clamp(pitch,-25,45)*(float)Math.PI/180;}
        String walking=model.equals("SculkCentipedeModel")?"CRAWL":"WALK";
        float speed=model.equals("SculkSnapperModel")||model.equals("PotModel")?2.5F:model.equals("SculkCentipedeModel")?2:1;
        animate(walking,swing*speed/20F,Math.min(amount*2.5F,1));
        float attack=entity instanceof AnimatedCreature?((AnimatedCreature)entity).attackAge(age):Float.POSITIVE_INFINITY;
        if(entity instanceof Stalker&&((Stalker)entity).ringTicks()>0)attack=(200-((Stalker)entity).ringTicks())/20F;
        if(entity instanceof SculkSnapper&&((SculkSnapper)entity).isSitting()){animate("SIT",age/20F,1);return;}
        String attackName=animations.has("BITE")?"BITE":"ATTACK";
        JsonObject attackDefinition=animations.getAsJsonObject(attackName);
        if(attackDefinition!=null&&attack<attackDefinition.get("length").getAsFloat())animate(attackName,attack,1);
        else animate("IDLE",age/20F,1);
        if(entity instanceof net.minecraft.entity.EntityLivingBase&&((net.minecraft.entity.EntityLivingBase)entity).hurtTime>0)animate("DAMAGE",(10-((net.minecraft.entity.EntityLivingBase)entity).hurtTime)/20F,1);
    }
    private void animate(String name,float seconds,float weight){
        JsonObject animation=animations.getAsJsonObject(name);if(animation==null||weight<=0)return;
        float length=animation.get("length").getAsFloat();if(animation.get("loop").getAsBoolean()&&length>0)seconds%=length;
        for(JsonElement e:animation.getAsJsonArray("channels")){
            JsonObject c=e.getAsJsonObject();Bone b=bones.get(c.get("bone").getAsString());if(b==null)continue;
            JsonArray f=c.getAsJsonArray("frames");if(f.size()==0)continue;
            int next=0;while(next<f.size()-1&&f.get(next).getAsJsonObject().get("time").getAsFloat()<seconds)next++;
            int previous=Math.max(0,next-1);JsonObject a=f.get(previous).getAsJsonObject(),z=f.get(next).getAsJsonObject();
            float start=a.get("time").getAsFloat(),end=z.get("time").getAsFloat();
            float t=previous==next?0:MathHelper.clamp((seconds-start)/(end-start),0,1);
            float[] target=c.get("target").getAsString().equals("ROTATION")?b.r:c.get("target").getAsString().equals("POSITION")?b.p:b.s;
            for(int axis=0;axis<3;axis++){
                float v1=value(a,axis),v2=value(z,axis),v;
                if(z.get("interpolation").getAsString().equals("CATMULLROM")){
                    float v0=value(f.get(Math.max(0,previous-1)).getAsJsonObject(),axis),v3=value(f.get(Math.min(f.size()-1,next+1)).getAsJsonObject(),axis);
                    v=.5F*(2*v1+(v2-v0)*t+(2*v0-5*v1+4*v2-v3)*t*t+(3*v1-v0-3*v2+v3)*t*t*t);
                }else v=v1+(v2-v1)*t;
                target[axis]+=v*weight;
            }
        }
    }
    private static float value(JsonObject frame,int axis){return frame.getAsJsonArray("value").get(axis).getAsFloat();}
    private static final class Bone {
        final String parent;final float[] initial=new float[6],p=new float[3],r=new float[3],s=new float[3];
        final List<Bone> children=new ArrayList<>();final List<TexturedQuad> quads=new ArrayList<>();int displayList;boolean visible=true;
        Bone(JsonObject definition,int width,int height){
            parent=definition.get("parent").getAsString();for(int i=0;i<6;i++)initial[i]=definition.getAsJsonArray("pose").get(i).getAsFloat();
            for(JsonElement e:definition.getAsJsonArray("cubes"))cube(e.getAsJsonObject(),width,height);reset();
        }
        void reset(){for(int i=0;i<3;i++){p[i]=initial[i];r[i]=initial[i+3];s[i]=1;}}
        void cube(JsonObject c,int tw,int th){
            JsonArray a=c.getAsJsonArray("box");float x=a.get(0).getAsFloat(),y=a.get(1).getAsFloat(),z=a.get(2).getAsFloat();
            float w=a.get(3).getAsFloat(),h=a.get(4).getAsFloat(),d=a.get(5).getAsFloat(),inflate=a.get(6).getAsFloat();
            float x0=x-inflate,y0=y-inflate,z0=z-inflate,x1=x+w+inflate,y1=y+h+inflate,z1=z+d+inflate;
            boolean mirror=c.get("mirror").getAsBoolean();if(mirror){float tmp=x0;x0=x1;x1=tmp;}
            PositionTextureVertex[] v={vertex(x0,y0,z0),vertex(x1,y0,z0),vertex(x1,y1,z0),vertex(x0,y1,z0),vertex(x0,y0,z1),vertex(x1,y0,z1),vertex(x1,y1,z1),vertex(x0,y1,z1)};
            float u=c.getAsJsonArray("uv").get(0).getAsFloat(),t=c.getAsJsonArray("uv").get(1).getAsFloat();
            face(v,new int[]{5,1,2,6},u+d+w,t+d,u+d+w+d,t+d+h,tw,th,mirror);
            face(v,new int[]{0,4,7,3},u,t+d,u+d,t+d+h,tw,th,mirror);
            face(v,new int[]{5,4,0,1},u+d,t,u+d+w,t+d,tw,th,mirror);
            face(v,new int[]{2,3,7,6},u+d+w,t+d,u+d+w+w,t,tw,th,mirror);
            face(v,new int[]{1,0,3,2},u+d,t+d,u+d+w,t+d+h,tw,th,mirror);
            face(v,new int[]{4,5,6,7},u+d+w+d,t+d,u+d+w+d+w,t+d+h,tw,th,mirror);
        }
        private static PositionTextureVertex vertex(float x,float y,float z){return new PositionTextureVertex(x,y,z,0,0);}
        void face(PositionTextureVertex[] v,int[] indices,float u0,float v0,float u1,float v1,int tw,int th,boolean mirror){
            PositionTextureVertex[] vertices={v[indices[0]].setTexturePosition(u1/tw,v0/th),v[indices[1]].setTexturePosition(u0/tw,v0/th),v[indices[2]].setTexturePosition(u0/tw,v1/th),v[indices[3]].setTexturePosition(u1/tw,v1/th)};
            TexturedQuad q=new TexturedQuad(vertices);if(mirror)q.flipFace();quads.add(q);
        }
        void render(float scale){
            if(!visible)return;
            GlStateManager.pushMatrix();GlStateManager.translate(p[0]*scale,p[1]*scale,p[2]*scale);
            if(r[2]!=0)GlStateManager.rotate(r[2]*180F/(float)Math.PI,0,0,1);if(r[1]!=0)GlStateManager.rotate(r[1]*180F/(float)Math.PI,0,1,0);if(r[0]!=0)GlStateManager.rotate(r[0]*180F/(float)Math.PI,1,0,0);
            GlStateManager.scale(s[0],s[1],s[2]);
            if(displayList==0){displayList=GLAllocation.generateDisplayLists(1);GlStateManager.glNewList(displayList,GL11.GL_COMPILE);for(TexturedQuad q:quads)q.draw(Tessellator.getInstance().getBuffer(),scale);GlStateManager.glEndList();}
            GlStateManager.callList(displayList);for(Bone child:children)child.render(scale);GlStateManager.popMatrix();
        }
    }
}
