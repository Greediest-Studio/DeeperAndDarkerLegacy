"""Convert upstream Java mesh/keyframe declarations without flattening bone hierarchy."""
from pathlib import Path
import json
import math
import re
from import_upstream import ROOT, UPSTREAM, JAVA, OUT, write

NUMBER=r'-?\d+(?:\.\d*)?(?:[eE][+-]?\d+)?[fFdD]?'


def floats(text):
    parts=[p.strip() for p in text.split(',')]
    if any(not re.fullmatch(NUMBER,p) for p in parts):raise ValueError('Nonliteral mesh expression '+text)
    return [float(re.sub('[fFdD]$','',p)) for p in parts]


def convert_mesh(text):
    result={}
    pattern=r'public static LayerDefinition (\w+)\([^)]*\)\s*\{'
    for match in re.finditer(pattern,text):
        begin=match.end();depth=1;end=begin
        while depth:
            if text[end]=='{':depth+=1
            if text[end]=='}':depth-=1
            end+=1
        body=text[begin:end-1]
        root=re.search(r'PartDefinition (\w+)\s*=\s*\w+\.getRoot\(\)',body)
        if not root:raise ValueError('Mesh root not found')
        # A real mesh can contain a bone literally named "root". Its parent is
        # the synthetic mesh root, not that bone itself.
        names={root[1]:'$mesh'};bones=[]
        for part in re.finditer(r'(?:(?:PartDefinition\s+)?(\w+)\s*=\s*)?(\w+)\.addOrReplaceChild\("([^"]+)",\s*(.*?),\s*PartPose\.(offsetAndRotation|offset|ZERO)(?:\((.*?)\))?\);',body,re.S):
            variable,parent,name,cubes,pose_kind,pose_args=part.groups()
            if parent not in names:raise ValueError('Unknown parent '+parent)
            pose=[0.]*6 if pose_kind=='ZERO' else floats(pose_args)
            if len(pose)==3:pose += [0.]*3
            data={'name':name,'parent':names[parent],'pose':pose,'cubes':[]}
            uv=[0,0];mirror=False
            for call in re.finditer(r'\.(texOffs|mirror|addBox)\((.*?)\)(?=\s*(?:\.|$))',cubes,re.S):
                typ,args=call.groups()
                if typ=='texOffs':uv=floats(args)
                elif typ=='mirror':mirror=args.strip()!='false'
                else:
                    args=args.replace('CubeDeformation.NONE','0')
                    args=re.sub(r'new CubeDeformation\(('+NUMBER+r')\)',r'\1',args)
                    values=floats(args)
                    if len(values)==6:values.append(0.)
                    if len(values)!=7:raise ValueError('Unmapped box '+args)
                    data['cubes'].append({'box':values,'uv':uv.copy(),'mirror':mirror})
            if len(data['cubes'])!=cubes.count('.addBox('):raise ValueError('Box conversion mismatch '+name)
            bones.append(data)
            if variable:names[variable]=name
        if len(bones)!=body.count('.addOrReplaceChild('):raise ValueError('Bone conversion mismatch')
        size=re.search(r'LayerDefinition.create\(\w+,\s*(\d+),\s*(\d+)\)',body)
        if not size:raise ValueError('Dynamic texture size')
        result[match[1]]={'texture_size':[int(size[1]),int(size[2])],'bones':bones}
    return result


def animations(text):
    result={}
    for match in re.finditer(r'AnimationDefinition\s+(\w+)\s*=\s*AnimationDefinition.Builder.withLength\(('+NUMBER+r')\)(.*?)\.build\(\);',text,re.S):
        name,length,body=match.groups();channels=[]
        for channel in re.finditer(r'\.addAnimation\("([^"]+)",\s*new AnimationChannel\(AnimationChannel.Targets\.(\w+),(.*?)(?=\.addAnimation|$)',body,re.S):
            bone,target,frames_text=channel.groups();frames=[]
            for frame in re.finditer(r'new Keyframe\(('+NUMBER+r'),\s*KeyframeAnimations\.(\w+)\((.*?)\),\s*AnimationChannel.Interpolations\.(\w+)\)',frames_text):
                time,conversion,args,interpolation=frame.groups();values=floats(args)
                if conversion=='degreeVec':values=[math.radians(v) for v in values]
                elif conversion=='posVec':values[1]=-values[1]
                elif conversion=='scaleVec':values=[v-1 for v in values]
                else:raise ValueError('Unknown frame vector '+conversion)
                frames.append({'time':floats(time)[0],'value':values,'interpolation':interpolation})
            if len(frames)!=frames_text.count('new Keyframe('):raise ValueError('Frame conversion mismatch '+name)
            channels.append({'bone':bone,'target':target,'frames':frames})
        if len(channels)!=body.count('.addAnimation('):raise ValueError('Channel conversion mismatch '+name)
        result[name]={'length':floats(length)[0],'loop':'.looping()' in body,'channels':channels}
    return result


def main():
    models={};anims={};unsupported={}
    for source in (JAVA/'client/model').glob('*.java'):
        try:models[source.stem]=convert_mesh(source.read_text(encoding='utf-8'))
        except ValueError as error:unsupported[source.stem]=str(error)
    for source in (JAVA/'content/entities/animations').glob('*.java'):
        anims[source.stem]=animations(source.read_text(encoding='utf-8'))
    write(OUT/'meshes.json',models);write(OUT/'animations.json',anims)
    write(ROOT/'porting/model-conversion.json',{'models':list(models),'animations':list(anims),'manual_models':unsupported})
    print('Converted',len(models),'model classes and',sum(len(a) for a in anims.values()),'animations; manual models:',unsupported)


if __name__=='__main__':main()
