package dev.frostbound.wild.client;

import dev.frostbound.Frostbound;
import dev.frostbound.wild.apothecary.ApothecaryLooks;
import dev.frostbound.wild.archives.ArchivesLooks;
import dev.frostbound.wild.astral.AstralLooks;
import dev.frostbound.wild.bellflower.BellflowerLooks;
import dev.frostbound.wild.candycane.CandyCaneLooks;
import dev.frostbound.wild.caramel.CaramelLooks;
import dev.frostbound.wild.cathedral.CathedralLooks;
import dev.frostbound.wild.chocolate.ChocolateLooks;
import dev.frostbound.wild.clockwork.ClockworkLooks;
import dev.frostbound.wild.coral.CoralLooks;
import dev.frostbound.wild.crystal.CrystalLooks;
import dev.frostbound.wild.fjord.FjordLooks;
import dev.frostbound.wild.geyser.GeyserLooks;
import dev.frostbound.wild.gingerbread.GingerbreadLooks;
import dev.frostbound.wild.glacier.GlacierLooks;
import dev.frostbound.wild.marshmallow.MarshmallowLooks;
import dev.frostbound.wild.musicbox.MusicBoxLooks;
import dev.frostbound.wild.observatory.ObservatoryLooks;
import dev.frostbound.wild.orchard.OrchardLooks;
import dev.frostbound.wild.ornament.OrnamentLooks;
import dev.frostbound.wild.parish.ParishLooks;
import dev.frostbound.wild.patchwork.PatchworkLooks;
import dev.frostbound.wild.pine.PineLooks;
import dev.frostbound.wild.praline.PralineLooks;
import dev.frostbound.wild.realm.RealmLooks;
import dev.frostbound.wild.reefs.ReefsLooks;
import dev.frostbound.wild.sleighbell.SleighBellLooks;
import dev.frostbound.wild.snowglobe.SnowglobeLooks;
import dev.frostbound.wild.solstice.SolsticeLooks;
import dev.frostbound.wild.tinsel.TinselLooks;
import dev.frostbound.wild.toybox.ToyboxLooks;
import dev.frostbound.wild.train.TrainLooks;
import dev.frostbound.wild.tundra.TundraLooks;
import dev.frostbound.wild.waxwood.WaxwoodLooks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** The looks of the creatures of all lands. */
@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class WildClient {
    public WildClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createEntityRenderers(Frostbound.MODID);
        CandyCaneLooks.register(renderers);
        GingerbreadLooks.register(renderers);
        OrnamentLooks.register(renderers);
        CrystalLooks.register(renderers);
        ClockworkLooks.register(renderers);
        ToyboxLooks.register(renderers);
        TinselLooks.register(renderers);
        SleighBellLooks.register(renderers);
        AstralLooks.register(renderers);
        ObservatoryLooks.register(renderers);
        TundraLooks.register(renderers);
        PineLooks.register(renderers);
        GlacierLooks.register(renderers);
        FjordLooks.register(renderers);
        BellflowerLooks.register(renderers);
        MusicBoxLooks.register(renderers);
        SnowglobeLooks.register(renderers);
        GeyserLooks.register(renderers);
        WaxwoodLooks.register(renderers);
        ArchivesLooks.register(renderers);
        PatchworkLooks.register(renderers);
        OrchardLooks.register(renderers);
        ApothecaryLooks.register(renderers);
        CaramelLooks.register(renderers);
        CoralLooks.register(renderers);
        ChocolateLooks.register(renderers);
        CathedralLooks.register(renderers);
        ParishLooks.register(renderers);
        MarshmallowLooks.register(renderers);
        TrainLooks.register(renderers);
        PralineLooks.register(renderers);
        SolsticeLooks.register(renderers);
        RealmLooks.register(renderers);
        ReefsLooks.register(renderers);
        renderers.register(bus);
    }
}
