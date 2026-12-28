package moblab;

import java.util.*;
import java.security.MessageDigest;
import static moblab.Assets.*;

// Run from selftest.py. The geometric expectations below don't use Mat.pose.
final class PlayerTest {
    static void near(String label,V actual,double x,double y,double z) {
        if(actual.sub(new V(x,y,z)).length()>1e-6)
            throw new AssertionError(fmt("%s: got %.9f %.9f %.9f",label,actual.x,actual.y,actual.z));
    }
    static JsonObject actor(String json) {
        JsonObject o=Json.parse(json).getAsJsonObject();
        o.addProperty("player",true);
        return o;
    }
    static void posture() {
        JsonObject o=actor("{\"crouch\":true}");
        var b=Player.pose(Mat.I,o);
        // Subtract the two-pixel render offset after scaling by 15/16.
        near("neck",b.get("head").t(),0,16.5775,0);
        near("torso",b.get("body").t(),0,17.515,0);
        near("waist",b.get("body").point(new V(0,-12,0)),0,17.515-11.25*Math.cos(.5),11.25*Math.sin(.5));
        for(int s:new int[]{1,-1}) {
            String side=s==1?"_r":"_l";
            near("shoulder",b.get("arm"+side).t(),-s*4.6875,15.64,0);
            Mat hip=b.get("leg"+side);
            near("hip",hip.t(),-s*1.78125,9.265,3.75);
            near("boot",hip.point(new V(0,-12,0)),-s*(1.78125+11.25*Math.sin(.005)),9.265-11.25*Math.cos(.005),3.75);
        }
        JsonObject keys=actor("{\"arms\":{\"right\":0},\"keys\":[{\"t\":1,\"crouch\":true,\"arms\":{\"right\":-90}}]}");
        if(flag(Scene.pose(keys,.999),"crouch") || !flag(Scene.pose(keys,1),"crouch")) throw new AssertionError("shift");
        near("smoothstep",PlayerPose.override(Scene.pose(keys,.25),"right",V.ZERO),-14.0625,0,0);
        JsonObject moving=actor("{\"crouch\":true,\"walk\":1,\"stride\":2}");
        new Motion(moving,null).sample(moving,0);
        PlayerPose walk=new PlayerPose(moving);
        if(Math.abs(walk.step-.3*Math.cos(.6*.6662))>1e-8) throw new AssertionError("sneak walk");
    }
    static void grip(Assets a,String name,int s,V center,V axis,V expected,double scale) throws Exception {
        String side=s==1?"_r":"_l";
        JsonObject o=actor("{}");
        o.addProperty(s==1?"item":"offhand",name);
        var b=Player.pose(Mat.I,o);
        // Shoulder + Rz(-s*0.1) Rx(18 degrees) (-s,-10,-2), all scaled by 15/16.
        near(name+" fist",b.get("hand"+side).t(),-s*6.452602439,12.438494867,-4.68026529);
        HeldItem held=new HeldItem(a,name,s,"none",0,false);
        JsonObject idle=held.definition();
        if(name.equals("bow")) idle=obj(idle,"on_false");
        Mat model=b.get("grip"+side).then(held.display(a.models.load(str(idle,"model",""),0)));
        near(name+" center",model.point(V.ONE.mul(8)),s*center.x,center.y,center.z);
        near(name+" direction",model.vector(axis).unit(),s*expected.x,expected.y,expected.z);
        if(Math.abs(model.x().length()-.9375*scale)>1e-7) throw new AssertionError(name+" scale");
    }
    static String snapshot(Assets assets,JsonObject actor) throws Exception {
        JsonObject scene=new JsonObject(),request=new JsonObject();
        JsonArray actors=new JsonArray();
        actors.add(actor);
        scene.add("actors",actors);
        request.add("scene",scene);
        request.addProperty("size",144);
        request.addProperty("view","three_quarter");
        var image=new Preview(assets,request,false).picture();
        // Hash ARGB only. PNG compression, sheet fonts and paths are machine-specific.
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        for(int y=0;y<144;y++) for(int x=0;x<144;x++) {
            int color=image.getRGB(x,y);
            for(int shift=24;shift>=0;shift-=8) hash.update((byte)(color>>>shift));
        }
        return HexFormat.of().formatHex(hash.digest());
    }
    public static void main(String[] args) throws Exception {
        Assets a=new Assets(args[0],"");
        posture();
        V diagonal=new V(1,1,0);
        for(int sign:new int[]{1,-1}) {
            grip(a,"iron_sword",sign,new V(-6.292407595,14.035099915,-8.10187551),diagonal,
                new V(.013894126,.138477815,-.990268069),.85);
            grip(a,"bow",sign,new V(-5.355097651,13.986291597,-2.172775742),diagonal,
                new V(.210421866,.364439487,-.90714194),.9);
            grip(a,"stone",sign,new V(-6.38029723,13.159135172,-6.909304),new V(0,1,0),
                new V(.099696598,.993640547,.052335956),.375);
        }
        for(var entry:json(a.bytes("tools/moblab/player-snapshots.json")).entrySet()) {
            JsonObject test=entry.getValue().getAsJsonObject();
            JsonObject actor=obj(test,"actor");
            actor.addProperty("player",true);
            String result=snapshot(a,actor);
            if(!result.equals(str(test,"sha256",""))) throw new AssertionError(entry.getKey()+" got "+result);
        }
    }
}
