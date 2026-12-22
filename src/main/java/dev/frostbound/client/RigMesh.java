package dev.frostbound.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Turns a rig drawn with tools/mobs/riglib.py into a vanilla model layer, for models that use vanilla animation code instead of GeckoLib.
 * Rigs count Y upwards from the feet; vanilla models hang down from Y = 24. Rotations are the same in both.
 */
public final class RigMesh {
    private record Bone(PartDefinition part, float[] pivot) {}

    public static LayerDefinition load(String name) {
        JsonObject geometry;
        String path = "/assets/frostbound/rigs/" + name + ".json";
        try (var in = RigMesh.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing rig " + path);
            geometry = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
        var mesh = new MeshDefinition();
        Map<String, Bone> bones = new HashMap<>();
        for (var element : geometry.getAsJsonArray("bones")) {
            var bone = element.getAsJsonObject();
            var parent = bone.has("parent") ? bones.get(bone.get("parent").getAsString()) : new Bone(mesh.getRoot(), new float[]{0, 24, 0});
            float[] pivot = floats(bone, "pivot");
            var plain = CubeListBuilder.create();
            var cubes = bone.has("cubes") ? bone.getAsJsonArray("cubes") : new JsonArray();
            for (var cube : cubes) if (!cube.getAsJsonObject().has("rotation")) box(plain, cube.getAsJsonObject(), pivot);
            var part = parent.part.addOrReplaceChild(bone.get("name").getAsString(), plain, pose(pivot, parent.pivot, floats(bone, "rotation")));
            int turned = 0;
            for (var c : cubes) {
                var cube = c.getAsJsonObject();
                if (!cube.has("rotation")) continue;
                float[] about = floats(cube, "pivot");
                part.addOrReplaceChild("turned_" + turned++, box(CubeListBuilder.create(), cube, about), pose(about, pivot, floats(cube, "rotation")));
            }
            bones.put(bone.get("name").getAsString(), new Bone(part, pivot));
        }
        var size = geometry.getAsJsonObject("description");
        return LayerDefinition.create(mesh, size.get("texture_width").getAsInt(), size.get("texture_height").getAsInt());
    }

    private static CubeListBuilder box(CubeListBuilder to, JsonObject cube, float[] pivot) {
        float[] at = floats(cube, "origin"), size = floats(cube, "size"), uv = floats(cube, "uv");
        return to.texOffs((int)uv[0], (int)uv[1]).mirror(cube.has("mirror"))
                .addBox(at[0] - pivot[0], pivot[1] - at[1] - size[1], at[2] - pivot[2], size[0], size[1], size[2],
                        new CubeDeformation(cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0));
    }

    private static PartPose pose(float[] pivot, float[] parent, float[] degrees) {
        float turn = (float)(Math.PI / 180);
        return PartPose.offsetAndRotation(pivot[0] - parent[0], parent[1] - pivot[1], pivot[2] - parent[2],
                degrees[0] * turn, degrees[1] * turn, degrees[2] * turn);
    }

    private static float[] floats(JsonObject from, String key) {
        var out = new float[3];
        if (from.has(key)) for (int i = 0; i < from.getAsJsonArray(key).size(); i++) out[i] = from.getAsJsonArray(key).get(i).getAsFloat();
        return out;
    }

    private RigMesh() {}
}
