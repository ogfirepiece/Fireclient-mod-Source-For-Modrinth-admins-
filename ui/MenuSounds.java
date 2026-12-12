package com.fireclient.mod.client.ui;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;

/** Menu sounds: a keyboard thock on every button press. */
public final class MenuSounds {
	private static final SoundEvent CLICK = SoundEvent.createVariableRangeEvent(FireClientMod.id("key_click"));
	private static final SoundEvent TICK = SoundEvent.createVariableRangeEvent(FireClientMod.id("wheel_tick"));
	private static final SoundEvent WIN = SoundEvent.createVariableRangeEvent(FireClientMod.id("wheel_win"));
	private static final SoundEvent OPEN = SoundEvent.createVariableRangeEvent(FireClientMod.id("menu_open"));
	private static final SoundEvent RINGTONE = SoundEvent.createVariableRangeEvent(FireClientMod.id("ringtone"));
	private static final SoundEvent RINGBACK = SoundEvent.createVariableRangeEvent(FireClientMod.id("ringback"));
	private static final SoundEvent HANGUP = SoundEvent.createVariableRangeEvent(FireClientMod.id("hangup"));
	private static final SoundEvent NOTIFY = SoundEvent.createVariableRangeEvent(FireClientMod.id("notify"));
	private static final SoundEvent SHUTTER = SoundEvent.createVariableRangeEvent(FireClientMod.id("shutter"));
	private static long lastClick;

	private static SoundInstance ringing;
	private static SoundInstance ringingBack;


	public static void ringtone() {
		stopRings();
		ringing = playAlways(RINGTONE, 1.0F, 0.9F);
	}

	public static void ringback() {
		stopRings();
		ringingBack = playAlways(RINGBACK, 1.0F, 0.7F);
	}


	public static void stopRings() {
		try {
			var sm = Minecraft.getInstance().getSoundManager();
			if (ringing != null) {
				sm.stop(ringing);
			}
			if (ringingBack != null) {
				sm.stop(ringingBack);
			}
		} catch (Throwable ignored) {
		}
		ringing = null;
		ringingBack = null;
	}

	public static void shutter(float pitch) {
		playAlways(SHUTTER, pitch, 0.8F);
	}

	public static void hangup() {
		playAlways(HANGUP, 1.0F, 0.8F);
	}

	public static void notifyMsg() {
		playAlways(NOTIFY, 1.0F, 0.8F);
	}

	private static SoundInstance playAlways(SoundEvent event, float pitch, float volume) {
		try {
			SoundInstance inst = SimpleSoundInstance.forUI(event, pitch, volume);
			Minecraft.getInstance().getSoundManager().play(inst);
			return inst;
		} catch (Throwable ignored) {
			return null;
		}
	}


	public static void open() {
		play(OPEN, 1.0F, 0.8F);
	}

	public static void tick() {
		play(TICK, 1.0F, 0.5F);
	}

	public static void win() {
		play(WIN, 1.0F, 0.8F);
	}

	private MenuSounds() {
	}


	public static void click() {
		long now = System.currentTimeMillis();
		if (now - lastClick < 40L) {
			return;
		}
		lastClick = now;
		play(CLICK, 0.96F + (float) Math.random() * 0.08F, 0.7F);
	}

	private static void play(SoundEvent event, float pitch, float volume) {
		if (!ModConfig.get().menuSounds) {
			return;
		}
		try {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
		} catch (Throwable ignored) {
		}
	}
}
