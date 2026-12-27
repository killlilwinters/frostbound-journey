package moblab;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import static java.lang.Math.*;
import static moblab.Assets.*;

// Offline only. The MCP server never accepts a reference directory from a client.
public final class Compare {
    record Reference(JsonObject camera,BufferedImage game) {}
    record Fit(String clip,double time,double error) {}
    record Match(double iou,double mae,double bias,int pixels) {}
    static final int W=640,H=360;
    static boolean background(int color) {
        int r=color>>16&255,g=color>>8&255,b=color&255;
        return g>r*1.3 && g>b*1.5;
    }
    static BufferedImage reduce(BufferedImage input,int width,int height) {
        BufferedImage output=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        var g=output.createGraphics();
        g.drawImage(input,0,0,width,height,null); g.dispose();
        return output;
    }
    static Match match(BufferedImage game,BufferedImage rendered) {
        long error=0,bias=0;
        int both=0,total=0,actual=0;
        for(int y=0;y<game.getHeight();y++) for(int x=0;x<game.getWidth();x++) {
            int a=game.getRGB(x,y),b=rendered.getRGB(x,y);
            boolean real=!background(a),sim=(b>>>24)>0;
            if(real) actual++;
            if(real || sim) total++;
            if(real && sim) {
                both++;
                for(int shift=0;shift<24;shift+=8) {
                    int d=(b>>shift&255)-(a>>shift&255);
                    error+=abs(d); bias+=d;
                }
            }
        }
        return new Match((double)both/max(1,total),error/(3.*max(1,both)),bias/(3.*max(1,both)),actual);
    }
    static BufferedImage render(Preview p,JsonObject camera,String clip,double time,int w,int h) throws IOException {
        p.o.addProperty("animation",clip);
        var cam=new Camera(camera,str(camera,"view","front"));
        return p.render(time,cam,1,w,h).image;
    }
    static Fit test(Preview p,List<Reference> views,Fit best,String clip,double t) throws IOException {
        double loss=0;
        for(var ref:views) {
            BufferedImage img=render(p,ref.camera,clip,t,ref.game.getWidth(),ref.game.getHeight());
            Match m=match(ref.game,img);
            loss+=100*(1-m.iou)+m.mae*.25;
        }
        return loss<best.error?new Fit(clip,t,loss):best;
    }
    static Fit fit(Preview p,List<Reference> refs) throws IOException {
        var views=refs.stream().limit(2).map(r->new Reference(r.camera,reduce(r.game,256,144))).toList();
        Rig rig=p.rigs.getFirst();
        Fit best=test(p,views,new Fit("rest",0,Double.MAX_VALUE),"rest",0);
        for(Clip c:rig.clips.values()) {
            if(!c.name().matches("misc\\.(idle|lurk|dormant|sleep|crack|rise)|pose\\..*|rise\\..*")) continue;
            for(int i=0;i<=32;i++) best=test(p,views,best,c.name(),i*c.length()/32);
        }
        if(!best.clip.equals("rest")) {
            double t=best.time, length=rig.duration(best.clip);
            for(int i=-8;i<=8;i++) best=test(p,views,best,best.clip,clamp(t+i*length/256,0,length));
        }
        return best;
    }
    static List<Reference> load(Path directory,List<JsonObject> cameras) throws IOException {
        List<Reference> refs=new ArrayList<>();
        for(JsonObject cam:cameras) {
            String file=str(cam,"file","");
            require(file.matches("[a-z0-9_]+\\.png"),"Invalid reference name");
            Path path=directory.resolve(file);
            if(!Files.isRegularFile(path)) continue;
            var game=ImageIO.read(path.toFile());
            refs.add(new Reference(cam,reduce(game,W,H)));
        }
        return refs;
    }
    static BufferedImage compare(Preview p,List<Reference> refs,Fit fit,PrintWriter log) throws IOException {
        String name=p.rigs.getFirst().name;
        BufferedImage sheet=new BufferedImage(2*W,refs.size()*(H+26),BufferedImage.TYPE_INT_RGB);
        var g=sheet.createGraphics();
        g.setColor(new Color(0x182333)); g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
        g.setFont(new Font("Dialog",Font.BOLD,14));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int y=0;
        for(Reference ref:refs) {
            JsonObject cam=ref.camera;
            String view=str(cam,"view","");
            BufferedImage img=render(p,cam,fit.clip,fit.time,W,H);
            Match m=match(ref.game,img);
            String stats=fmt("IoU %.1f%%    RGB error %.1f    bias %+.1f",100*m.iou,m.mae,m.bias);
            log.println(fmt("%s,%s,%s,%.4f,%.4f,%.2f,%.2f,%d",name,view,fit.clip,fit.time,m.iou,m.mae,m.bias,m.pixels));
            g.setColor(Color.WHITE);
            g.drawString("Minecraft    /    "+name+"    /    "+view,10,y+18);
            g.drawString("Moblab    /    "+fit.clip+fmt(" %.2fs    /    ",fit.time)+stats,W+10,y+18);
            y+=26;
            g.drawImage(ref.game,0,y,null);
            g.setColor(new Color(0x5e9831)); g.fillRect(W,y,W,H);
            g.drawImage(img,W,y,null);
            y+=H;
        }
        g.dispose();
        return sheet;
    }
    public static void main(String... args) throws Exception {
        ImageIO.setUseCache(false);
        Assets assets=new Assets(Path.of(".").toAbsolutePath().toString(),"");
        Path directory=Path.of(args[0]);
        var manifest=json(Files.readAllBytes(directory.resolve("cameras.json")));
        Map<String,List<JsonObject>> cameras=new LinkedHashMap<>();
        for(JsonElement e:arr(manifest,"pictures")) {
            JsonObject cam=e.getAsJsonObject();
            String name=id(str(cam,"entity","").replace(assets.namespace+":",""));
            if(args.length==1 || Arrays.asList(args).contains(name)) cameras.computeIfAbsent(name,k->new ArrayList<>()).add(cam);
        }
        Path out=Files.createTempDirectory(assets.outputDirectory(),"comparison-");
        System.out.println(out);
        try(var log=new PrintWriter(Files.newBufferedWriter(out.resolve("metrics.csv")))) {
            log.println("mob,view,clip,seconds,iou,mae,bias,game_pixels");
            for(var entry:cameras.entrySet()) {
                String name=entry.getKey();
                var refs=load(directory,entry.getValue());
                if(refs.isEmpty()) { System.out.println(name+" missing"); continue; }
                JsonObject o=new JsonObject(); o.addProperty("mob",name);o.addProperty("background","transparent");
                o.addProperty("yaw",0);
                Preview preview=new Preview(assets,o,false);
                Fit fit=fit(preview,refs);
                System.out.println(name+" "+refs.size()+" "+fit);
                var image=compare(preview,refs,fit,log);
                Files.write(out.resolve(name+".png"),Moblab.png(image));
                log.flush();
            }
        }
    }
}
