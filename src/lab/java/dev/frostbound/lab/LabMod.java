package dev.frostbound.lab;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Dev only, see {@link WorldLab}. */
@Mod("frostboundlab")
public final class LabMod {
    public LabMod() {
        if (Witness.ON) NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> new Thread(() -> WorldLab.run(e.getServer()), "world lab").start());
    }
}
