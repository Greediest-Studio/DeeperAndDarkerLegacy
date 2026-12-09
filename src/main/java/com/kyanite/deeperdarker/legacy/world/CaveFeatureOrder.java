package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.util.*;

/** FeatureSorter's ordered graph, DFS postorder and per-step indices. */
final class CaveFeatureOrder {
    final List<Node> ordered=new ArrayList<>();
    static final class Node {
        final String id;final int step,discovery;int index;
        final Set<OthersideBiomes.CaveBiome> owners=new HashSet<>();
        Node(String id,int step,int discovery){this.id=id;this.step=step;this.discovery=discovery;}
    }
    CaveFeatureOrder(){
        Map<String,Integer> discovery=new LinkedHashMap<>();Map<String,Node> nodes=new HashMap<>();
        Comparator<Node> comparator=Comparator.comparingInt((Node n)->n.step).thenComparingInt(n->n.discovery);
        Map<Node,Set<Node>> graph=new TreeMap<>(comparator);
        for(OthersideBiomes.CaveBiome biome:OthersideBiomes.BIOMES.values()){
            List<Node> path=new ArrayList<>();JsonArray steps=biome.source.getAsJsonArray("features");
            for(int step=0;step<steps.size();step++)for(JsonElement entry:steps.get(step).getAsJsonArray()){
                String id=entry.getAsString(),key=step+"/"+id;int ordinal=discovery.computeIfAbsent(id,k->discovery.size());
                Node node=nodes.get(key);if(node==null){node=new Node(id,step,ordinal);nodes.put(key,node);}
                node.owners.add(biome);path.add(node);
            }
            for(int i=0;i<path.size();i++){
                Set<Node> children=graph.computeIfAbsent(path.get(i),k->new TreeSet<>(comparator));
                if(i+1<path.size())children.add(path.get(i+1));
            }
        }
        Set<Node> done=new HashSet<>(),active=new HashSet<>();
        for(Node node:graph.keySet())visit(node,graph,done,active);
        Collections.reverse(ordered);int step=-1,index=0;
        for(Node node:ordered){if(step!=node.step){step=node.step;index=0;}node.index=index++;}
    }
    private void visit(Node node,Map<Node,Set<Node>> graph,Set<Node> done,Set<Node> active){
        if(done.contains(node))return;if(!active.add(node))throw new IllegalStateException("DAD feature ordering cycle: "+node.id);
        for(Node child:graph.get(node))visit(child,graph,done,active);
        active.remove(node);done.add(node);ordered.add(node);
    }
}
