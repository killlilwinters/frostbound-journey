package moblab;

import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Assets {
    static final String BASE = "src/main/resources/assets/frostbound/";
    static final String GEO = BASE + "geckolib/models/entity/";
    static final String VANILLA = "C:/dev/christmas-minecraft-mod/run/pack/prod/mc/versions/26.4.1/26.4.1.jar";
    static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    static final int LIMIT = 2 << 20;
    static final Map<String, Rig> rigs = cache(48);
    static final Map<String, Skin> skins = cache(96);
    static ZipFile jar;
    final Path root;
    final String ref;
    final Map<String,byte[]> snapshot = new HashMap<>();

    static <T> Map<String,T> cache(int limit) {
        return Collections.synchronizedMap(new LinkedHashMap<>(16, .75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String,T> e) { return size() > limit; }
        });
    }

    static void require(boolean test, String reason) {
        if (!test) throw new IllegalArgumentException(reason);
    }
    static String id(String s) {
        require(s.matches("[a-z0-9_-]+(?:/[a-z0-9_-]+)*"), "Invalid asset name " + s);
        return s;
    }
    static String str(JsonObject o, String key, String def) {
        return o.has(key) ? o.get(key).getAsString() : def;
    }
    static double num(JsonObject o, String key, double def) {
        double v = o.has(key) ? o.get(key).getAsDouble() : def;
        require(Double.isFinite(v), "Invalid " + key);
        return v;
    }
    static boolean flag(JsonObject o,String key) { return o.has(key) && o.get(key).getAsBoolean(); }
    static int count(JsonObject o,String key,int def,int min,int max) {
        int n = (int)num(o,key,def);
        require(n>=min && n<=max,key+" must be "+min+".."+max);
        return n;
    }
    static JsonObject obj(JsonObject o,String key) {
        return o.has(key) ? o.getAsJsonObject(key) : new JsonObject();
    }
    static JsonArray arr(JsonObject o,String key) {
        return o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
    }
    static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data,UTF_8)).getAsJsonObject();
    }
    static String fmt(String pattern,Object... args) { return String.format(Locale.US,pattern,args); }

    Assets(String path, String ref) throws IOException {
        Path p = Path.of(path);
        require(p.isAbsolute() && !path.startsWith("\\\\") && !path.startsWith("//"),"Use a local absolute root");
        root = p.toRealPath();
        require(Files.isDirectory(file(GEO)), "Expected a Frostbound checkout");
        this.ref = ref;
    }
    Path file(String relative) throws IOException {
        require(relative.matches("[a-zA-Z0-9._/ -]+") && !relative.contains("..") && !relative.startsWith("/"), "Invalid relative path");
        Path p = root.resolve(relative);
        Path parent = p;
        while (!Files.exists(parent, LinkOption.NOFOLLOW_LINKS)) parent = parent.getParent();
        require(parent.toRealPath().startsWith(root), "Path outside root");
        return p;
    }
    Path output(String suffix) throws IOException {
        Path out = root;
        for (String part : List.of("run","moblab")) {
            out = out.resolve(part);
            try { Files.createDirectory(out); } catch (FileAlreadyExistsException ignored) {}
            require(out.toRealPath().equals(out), "Output directory must be local to checkout");
        }
        return Files.createTempFile(out,"mob-",suffix);
    }
    List<String> names() throws IOException {
        Path base = file(GEO);
        try (var files = Files.walk(base,6)) {
            return files.filter(p -> p.toString().endsWith(".geo.json"))
                .map(p -> base.relativize(p).toString().replace('\\','/').replace(".geo.json","")).sorted().toList();
        }
    }
    static byte[] read(InputStream in) throws IOException {
        byte[] data = in.readNBytes(LIMIT+1);
        require(data.length<=LIMIT,"File exceeds 2 MiB");
        return data;
    }
    byte[] bytes(String path) throws IOException {
        if (!ref.isEmpty()) return snapshot.get(path);
        Path file = file(path);
        if (!Files.exists(file)) return null;
        try (InputStream in=Files.newInputStream(file)) { return read(in); }
    }
    void git(List<String> paths) throws IOException {
        require(ref.matches("[a-zA-Z0-9_][a-zA-Z0-9_./~^-]{0,119}"), "Use a branch, tag or commit");
        Process proc = new ProcessBuilder("git","--no-optional-locks","--no-lazy-fetch","cat-file","--batch")
            .directory(root.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try (var in = new BufferedInputStream(proc.getInputStream()); var out = proc.getOutputStream()) {
            for (String path : paths) {
                out.write((ref+":"+path+"\n").getBytes(UTF_8));
                out.flush();
                StringBuilder line = new StringBuilder();
                for (int b; (b=in.read())!='\n';) {
                    require(b>=0 && line.length()<512,"Could not read Git ref " + ref);
                    line.append((char)b);
                }
                if (line.toString().endsWith(" missing")) continue;
                String[] fields = line.toString().split(" ");
                require(fields.length==3 && fields[1].equals("blob"),"Expected a Git blob");
                int len = Integer.parseInt(fields[2]);
                require(len>=0 && len<=LIMIT,"Oversized Git blob");
                snapshot.put(path,in.readNBytes(len));
                require(in.read()=='\n',"Incomplete Git output");
            }
        } finally { proc.destroy(); }
    }
    static synchronized byte[] vanilla(String path) throws IOException {
        if (jar==null) jar=new ZipFile(VANILLA);
        ZipEntry entry = jar.getEntry("assets/minecraft/"+path);
        if (entry==null) return null;
        try (var in=jar.getInputStream(entry)) { return read(in); }
    }
    String stamp(String relative) throws IOException {
        Path p=file(relative);
        if (!Files.exists(p)) return p+"-";
        return p+":"+Files.getLastModifiedTime(p)+":"+Files.size(p);
    }
    Rig rig(String name,String variant) throws IOException {
        id(name);
        if (variant.isEmpty() && (name.equals("gift_mimic") || name.equals("runaway_parcel"))) variant="red";
        String texture=BASE+"textures/entity/"+name+(variant.isEmpty()?"":"_"+id(variant));
        List<String> paths=List.of(GEO+name+".geo.json", BASE+"geckolib/animations/entity/"+name+".animation.json",
                texture+".png",texture+"_glowmask.png");
        StringBuilder key=new StringBuilder();
        if (ref.isEmpty()) {
            for (String p:paths) key.append(stamp(p));
            Rig hit=rigs.get(key.toString());
            if(hit!=null) return hit;
        } else git(paths);
        byte[] geo=bytes(paths.get(0)), anim=bytes(paths.get(1)), tex=bytes(paths.get(2)), glow=bytes(paths.get(3));
        require(geo!=null,"Missing geometry for "+name+" "+ref);
        Rig rig=new Rig(name,json(geo),anim==null?new JsonObject():json(anim),tex,glow);
        if (ref.isEmpty() && rig.weight<800_000) rigs.put(key.toString(),rig);
        return rig;
    }
    Skin skin(String path) throws IOException {
        boolean mod=path.startsWith("frostbound:");
        String rel="textures/"+id(path.substring(path.indexOf(':')+1))+".png";
        String key=mod?stamp(BASE+rel):rel;
        Skin skin=skins.get(key);
        if(skin==null) {
            byte[] data=mod?bytes(BASE+rel):vanilla(rel);
            require(data!=null,"Missing "+path);
            skin=new Skin(data);
            if(skin.pixels.length<=32768) skins.put(key,skin);
        }
        return skin;
    }
}

final class Skin {
    final int w,h;
    final int[] pixels;
    Skin(byte[] data) throws IOException {
        var header=java.nio.ByteBuffer.wrap(data);
        Assets.require(data.length>=24 && header.getInt(0)==0x89504e47,"Expected PNG");
        w=header.getInt(16);
        h=header.getInt(20);
        Assets.require(w>0 && h>0 && (long)w*h<=1048576, "Texture exceeds one megapixel");
        BufferedImage image=ImageIO.read(new ByteArrayInputStream(data));
        pixels=image.getRGB(0,0,w,h,null,0,w);
    }
    Skin(int w,int h,int[] pixels) { this.w=w; this.h=h; this.pixels=pixels; }
    Skin(int argb) { w=h=1; pixels=new int[]{argb}; }
}
