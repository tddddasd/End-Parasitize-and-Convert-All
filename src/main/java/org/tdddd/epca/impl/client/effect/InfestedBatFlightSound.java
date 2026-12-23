package org.tdddd.epca.impl.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.InfestedBat;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

/** One positional, gapless loop per tracked flying bat. No sound survives its world. */
public final class InfestedBatFlightSound extends AbstractTickableSoundInstance {
    private static final WeakHashMap<InfestedBat, Flight> FLIGHTS = new WeakHashMap<>();
    private static final class Flight {
        int delay = 14; // takeoff.ogg is 0.702 seconds at pitch 1.
        int retry;
        InfestedBatFlightSound sound;
    }

    private final WeakReference<InfestedBat> owner;

    private InfestedBatFlightSound(InfestedBat bat) {
        super(ModSoundEvents.INFESTED_BAT_LOOP.get(), SoundSource.HOSTILE, RandomSource.create());
        owner = new WeakReference<>(bat);
        looping = true;
        delay = 0;
        follow(bat);
    }

    private void follow(InfestedBat bat) {
        x = bat.getX();
        y = bat.getY();
        z = bat.getZ();
    }

    public static void update(InfestedBat bat) {
        Minecraft client = Minecraft.getInstance();
        if (bat.level() != client.level) return;
        if (!bat.isInBatFlight()) {
            Flight old = FLIGHTS.remove(bat);
            if (old != null && old.sound != null) old.sound.stop();
            return;
        }
        Flight flight = FLIGHTS.computeIfAbsent(bat, key -> new Flight());
        if (flight.delay > 0) {
            flight.delay--;
            return;
        }
        if (flight.retry > 0) {
            flight.retry--;
            return;
        }
        var manager = client.getSoundManager();
        if (flight.sound != null && !flight.sound.isStopped() && manager.isActive(flight.sound)) return;
        // A resource reload, muted category or inaudible start can drop an instance.
        flight.retry = 19;
        if (bat.isSilent() || client.player == null || bat.distanceToSqr(client.player) > 256.0) return;
        flight.sound = new InfestedBatFlightSound(bat);
        manager.play(flight.sound);
    }

    @Override
    public void tick() {
        InfestedBat bat = owner.get();
        if (bat == null || bat.level() != Minecraft.getInstance().level || !bat.isInBatFlight() || bat.isSilent()) {
            stop();
            return;
        }
        follow(bat);
    }
}
