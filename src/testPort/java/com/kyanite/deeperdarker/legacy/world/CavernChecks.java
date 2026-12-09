package com.kyanite.deeperdarker.legacy.world;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import sculk.core.world.SculkCavernNoise;

/** Broad shape, seams, seed determinism and cache eviction, independent of palette/decoration. */
public final class CavernChecks {
    public static void run(BiConsumer<Boolean,String> check)throws Exception {
        long start=System.nanoTime();int oldAir=0,newAir=0,oldTall=0,newTall=0;
        for(long seed:new long[]{371748245L,12345L,-77127L}){
            SculkCavernNoise noise=new SculkCavernNoise(seed);OthersideNoise old=new OthersideNoise(seed);
            for(int cx=-8;cx<8;cx++){
                int cz=cx*3;
                SculkCavernNoise.Chunk a=noise.chunk(cx,cz),east=noise.chunk(cx+1,cz),south=noise.chunk(cx,cz+1);
                OthersideNoise.Grid previous=old.chunk(cx,cz);
                for(int y=-64;y<=64;y+=3)for(int p=0;p<=16;p+=4){
                    check.accept(Math.abs(a.density(16,y,p)-east.density(0,y,p))<1E-12,"cavern east seam");
                    check.accept(Math.abs(a.density(p,y,16)-south.density(p,y,0))<1E-12,"cavern south seam");
                }
                for(int x=0;x<16;x+=4)for(int z=0;z<16;z+=4){
                    int oldRun=0,newRun=0,oldMax=0,newMax=0;
                    check.accept(a.density(x,-64,z)>0&&a.density(x,64,z)>0,"solid cavern floor and ceiling");
                    for(int y=-64;y<64;y++){
                        if(previous.density(x,y,z)<=0){oldAir++;oldMax=Math.max(oldMax,++oldRun);}else oldRun=0;
                        if(a.density(x,y,z)<=0){newAir++;newMax=Math.max(newMax,++newRun);}else newRun=0;
                    }
                    if(oldMax>=32)oldTall++;if(newMax>=32)newTall++;
                }
            }
            double first=noise.chunk(-1,-1).density(7,-20,11);
            for(int i=0;i<40;i++)noise.chunk(i,50);
            check.accept(first==noise.chunk(-1,-1).density(7,-20,11),"cavern order and eviction determinism");
        }
        check.accept(newAir>oldAir,"larger aggregate cave volume");
        check.accept(newTall>oldTall,"more columns with at least 32 blocks of headroom");
        String metrics="{\"oldAir\":"+oldAir+",\"newAir\":"+newAir+",\"oldTallColumns\":"+oldTall+",\"newTallColumns\":"+newTall+",\"samplingMillis\":"+(System.nanoTime()-start)/1000000+"}";
        Path out=Paths.get(System.getProperty("dadl.test.output")).getParent();Files.createDirectories(out);
        Files.write(out.resolve("cavern-metrics.json"),metrics.getBytes(StandardCharsets.UTF_8));
        SculkCavernNoise n=new SculkCavernNoise(371748245L);OthersideNoise o=new OthersideNoise(371748245L);
        OthersideNoise.Grid[] oldSection=new OthersideNoise.Grid[32];SculkCavernNoise.Chunk[] newSection=new SculkCavernNoise.Chunk[32];
        for(int cx=-16;cx<16;cx++){oldSection[cx+16]=o.chunk(cx,0);newSection[cx+16]=n.chunk(cx,0);}
        StringBuilder picture=new StringBuilder("P2\n512 258\n255\n");
        for(int variant=0;variant<2;variant++)for(int y=64;y>=-64;y--){
            for(int x=-256;x<256;x++){
                double d=variant==0?oldSection[(x>>4)+16].density(x&15,y,8):newSection[(x>>4)+16].density(x&15,y,8);
                picture.append(d>0?40:225).append(' ');
            }picture.append('\n');
        }
        Files.write(out.resolve("cavern-section.pgm"),picture.toString().getBytes(StandardCharsets.US_ASCII));
        System.out.println("Cavern comparison "+metrics);
    }
}
