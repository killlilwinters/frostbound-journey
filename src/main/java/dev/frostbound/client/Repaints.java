package dev.frostbound.client;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Hooks {@link Repaint} into both ways the game loads pictures: sprites of the block and item atlases (a sprite source named
 * {@code frostbound:repainted} in assets/minecraft/atlases) and entity skins (assets/frostbound/repaints.json).
 */
public final class Repaints {
    private static final DeferredRegister<MapCodec<? extends SpriteSource>> SOURCES =
            DeferredRegister.create(ClientRegistries.SPRITE_SOURCE_TYPE, Frostbound.MODID);

    static void init(IEventBus modBus) {
        SOURCES.register("repainted", () -> Sprites.CODEC);
        SOURCES.register(modBus);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(Repaints::registerSkins));
    }

    /** A palette name on its own repaints a sprite in place; with {@code from} it makes a new sprite out of an old one. */
    private record Look(Optional<Identifier> from, String palette) {
        static final Codec<Look> CODEC = Codec.withAlternative(RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.optionalFieldOf("from").forGetter(Look::from),
                Codec.STRING.fieldOf("palette").forGetter(Look::palette)).apply(i, Look::new)), Codec.STRING, palette -> new Look(Optional.empty(), palette));
    }

    private record Sprites(Map<String, Repaint> palettes, Map<Identifier, Look> textures) implements SpriteSource {
        static final MapCodec<Sprites> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Repaint.CODEC).fieldOf("palettes").forGetter(Sprites::palettes),
                Codec.unboundedMap(Identifier.CODEC, Look.CODEC).fieldOf("textures").forGetter(Sprites::textures)).apply(i, Sprites::new));

        @Override
        public void run(ResourceManager resources, Output output) {
            textures.forEach((texture, look) -> resources.getResource(TEXTURE_ID_CONVERTER.idToFile(look.from.orElse(texture))).ifPresentOrElse(
                    resource -> output.add(texture, loader -> loader.loadSprite(texture, resource, (id, size, image, animation, extra, info) -> {
                        palettes.get(look.palette).apply(image);
                        return new SpriteContents(id, size, image, animation, extra, info);
                    })), () -> Frostbound.LOGGER.warn("Nothing to repaint at {}", texture)));
        }

        @Override
        public MapCodec<Sprites> codec() {
            return CODEC;
        }
    }

    private record Skin(Identifier from, String palette, Optional<Identifier> overlay) {
        static final Codec<Skin> CODEC = RecordCodecBuilder.create(i -> i.group(Identifier.CODEC.fieldOf("from").forGetter(Skin::from),
                Codec.STRING.fieldOf("palette").forGetter(Skin::palette),
                Identifier.CODEC.optionalFieldOf("overlay").forGetter(Skin::overlay)).apply(i, Skin::new));
    }

    private record Skins(Map<String, Repaint> palettes, Map<Identifier, Skin> textures) {
        static final Codec<Skins> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Repaint.CODEC).fieldOf("palettes").forGetter(Skins::palettes),
                Codec.unboundedMap(Identifier.CODEC, Skin.CODEC).fieldOf("textures").forGetter(Skins::textures)).apply(i, Skins::new));
    }

    private static void registerSkins() {
        Skins skins;
        try (var reader = new InputStreamReader(Repaints.class.getResourceAsStream("/assets/frostbound/repaints.json"), StandardCharsets.UTF_8)) {
            skins = Skins.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        skins.textures.forEach((texture, skin) -> Minecraft.getInstance().getTextureManager()
                .registerProvider(texture, new SkinProvider(skins.palettes.get(skin.palette), skin)));
    }

    private static final class SkinProvider extends TextureProvider2d {
        private final Repaint paint;
        private final Skin skin;

        SkinProvider(Repaint paint, Skin skin) {
            this.paint = paint;
            this.skin = skin;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier texture) throws IOException {
            var contents = TextureContents.load(resources, skin.from);
            paint.apply(contents.image());
            if (skin.overlay.isPresent())
                try (var overlay = TextureContents.load(resources, skin.overlay.get())) {
                    Repaint.layOver(contents.image(), overlay.image());
                }
            return contents;
        }
    }

    private Repaints() {}
}
