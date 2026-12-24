package dev.frostbound.sweet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The train between the Confectionery Works and the Citadel: the engine, three open cars for whoever wants to come along, and three with presents. There is never more than one. */
public final class SkyExpress {
    private static final int SEATS = 3, PRESENTS = 3;

    /** The train, if it is anywhere in the loaded part of this level. */
    public static @Nullable FestiveLocomotive find(ServerLevel level) {
        for (var e : level.getEntities(SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get(), FestiveLocomotive::sky)) if (e.isAlive()) return e;
        return null;
    }

    /** Sets it on this rail with its cars behind it. Null where there is no rail. */
    public static @Nullable FestiveLocomotive stand(ServerLevel level, BlockPos rail, Direction heading, boolean fired) {
        FestiveLocomotive engine = SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get().create(level, EntitySpawnReason.EVENT);
        if (engine == null) return null;
        List<AbstractMinecart> cars = new ArrayList<>();
        for (int k = 0; k < SEATS + PRESENTS; k++) {
            AbstractMinecart car = (k < SEATS ? EntityTypes.MINECART : SweetModule.GIFT_MINECART_TYPE.get()).create(level, EntitySpawnReason.EVENT);
            if (car instanceof GiftMinecart gifts) gifts.carry(k);
            if (car != null) cars.add(car);
        }
        if (!engine.stand(level, rail, heading, cars, fired)) return null;
        level.addFreshEntity(engine);
        cars.forEach(level::addFreshEntity);
        return engine;
    }

    /** Lets it come into sight further out on the line, on its way to a stop. False where there is no rail. */
    public static boolean come(ServerLevel level, BlockPos rail, Direction heading, boolean backwards) {
        FestiveLocomotive engine = stand(level, rail, heading, true);
        if (engine == null) return false;
        engine.come(backwards);
        return true;
    }

    /** Lights the fire under a train that has been standing cold. */
    public static void fire(FestiveLocomotive engine) {
        engine.fire(true);
        engine.whistle(1);
    }

    public static void whistle(FestiveLocomotive engine) { engine.whistle(1); }

    /** Takes it off the rails, wherever it is. */
    public static void remove(FestiveLocomotive engine) { engine.discard(); }

    private SkyExpress() {}
}
