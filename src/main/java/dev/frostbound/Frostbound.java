package dev.frostbound;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(Frostbound.MODID)
public final class Frostbound {
    public static final String MODID = "frostbound";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Frostbound(IEventBus modBus, ModContainer container) {
        LOGGER.info("The Frostbound Journey is waking up...");
    }
}
