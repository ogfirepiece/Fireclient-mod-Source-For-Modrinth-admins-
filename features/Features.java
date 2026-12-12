package com.fireclient.mod.client.features;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class Features {
	private static final class Swap<T> {
		private T saved;
		private boolean applied;

		void update(boolean want, OptionInstance<T> option, T value) {
			if (want) {
				if (!applied) {
					saved = option.get();
					applied = true;
				}
				if (!option.get().equals(value)) {
					option.set(value);
				}
			} else if (applied) {
				option.set(saved);
				applied = false;
			}
		}

		void restore(OptionInstance<T> option) {
			update(false, option, null);
		}
	}

	private static final Swap<Double> GAMMA = new Swap<>();
	private static final Swap<Boolean> SUBTITLES = new Swap<>();
	private static final Swap<Integer> GUI_SCALE = new Swap<>();
	private static final Swap<Double> CHAT_SCALE = new Swap<>();
	private static final Swap<Double> CHAT_BG = new Swap<>();
	private static final Map<SoundSource, Double> SOUND_SAVED = new EnumMap<>(SoundSource.class);

	private static final long[] TIMES = {1000L, 6000L, 12000L, 13000L, 18000L};
	private static final double[] CHAT_SCALES = {0.8, 1.0, 1.25};
	private static final String[] SOUND_NAMES = {"Ambient + weather", "Music", "Mobs", "Blocks"};
	private static final String[] TIME_NAMES = {"Day", "Noon", "Sunset", "Night", "Midnight"};
	private static final String[] CHAT_NAMES = {"Small", "Normal", "Large"};

	private static CameraType savedCamera;
	private static boolean smoothApplied;
	private static boolean glowApplied;
	private static long dropArmedAt;
	private static int ggAtTick = -1;
	private static int tickCount;
	private static Method dropMethod;
	private static boolean dropLooked;
	private static final Set<String> UNSUPPORTED = new HashSet<>();

	private Features() {
	}

	private static Screen current;

	public static void screenOpened(Screen s) {
		current = s;
	}

	public static void screenClosed(Screen s) {
		if (current == s) {
			current = null;
		}
	}

	static boolean hasScreen(Minecraft mc) {
		return current != null;
	}

	private static boolean on(String id) {
		return Modules.flag(id, false);
	}

	private static void unsupported(Minecraft mc, String id, String name) {
		if (UNSUPPORTED.add(id)) {
			Modules.setFlag(id, false);
			FireClientMod.LOGGER.warn("Module {} is not supported on this Minecraft version", name);
			if (mc.gui != null) {
				mc.gui.getChat().addClientSystemMessage(Component.literal("[FireClient] " + name + " is not supported on this Minecraft version."));
			}
		}
	}

	public static String sound(int i) {
		return SOUND_NAMES[Math.floorMod(i, SOUND_NAMES.length)];
	}

	public static String timeName(int i) {
		return TIME_NAMES[Math.floorMod(i, TIME_NAMES.length)];
	}

	public static String chatName(int i) {
		return CHAT_NAMES[Math.floorMod(i, CHAT_NAMES.length)];
	}

	public static void tick(Minecraft mc, KeyMapping freelookKey) {
		tickCount++;
		ModConfig c = ModConfig.get();
		var o = mc.options;

		GAMMA.update(on("brightness"), o.gamma(), 1.0);
		SUBTITLES.update(on("subtitles"), o.showSubtitles(), Boolean.TRUE);
		GUI_SCALE.update(on("uiscaling"), o.guiScale(), c.uiScale);
		boolean chat = on("customchat");
		CHAT_SCALE.update(chat, o.chatScale(), CHAT_SCALES[Math.floorMod(c.chatPreset, CHAT_SCALES.length)]);
		CHAT_BG.update(chat, o.textBackgroundOpacity(), 0.0);
		soundFilters(mc, c);
		smoothCamera(mc);
		Freelook.tick(mc, freelookKey);
		LowFirePack.tick(mc);

		if (mc.player == null || mc.level == null) {
			return;
		}
		timeChanger(mc, c);
		if (on("toastcontrol")) {
			clearToasts(mc);
		}
		lootGlow(mc);
		autoGg(mc);
	}

	public static void preTick(Minecraft mc) {
		if (!on("dropprevention") || mc.player == null || hasScreen(mc)) {
			return;
		}
		if (!dropLooked) {
			dropLooked = true;
			for (Method m : mc.player.getClass().getMethods()) {
				if (m.getName().equals("drop") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class) {
					dropMethod = m;
					break;
				}
			}
		}
		if (dropMethod == null) {
			return;
		}
		while (mc.options.keyDrop.consumeClick()) {
			long now = System.currentTimeMillis();
			if (now - dropArmedAt < 1000L) {
				dropArmedAt = 0L;
				try {
					Object ctrl = Refl.callStatic(Screen.class, "hasControlDown");
					Object ok = dropMethod.invoke(mc.player, Boolean.TRUE.equals(ctrl));
					if (Boolean.TRUE.equals(ok)) {
						mc.player.swing(InteractionHand.MAIN_HAND);
					}
				} catch (ReflectiveOperationException | RuntimeException e) {
					FireClientMod.LOGGER.warn("Drop Prevention could not drop the item", e);
				}
			} else {
				dropArmedAt = now;
				Overlays.notice("Press the drop key again to drop");
			}
		}
	}

	public static void shutdown() {
		Minecraft mc = Minecraft.getInstance();
		var o = mc.options;
		GAMMA.restore(o.gamma());
		SUBTITLES.restore(o.showSubtitles());
		GUI_SCALE.restore(o.guiScale());
		CHAT_SCALE.restore(o.chatScale());
		CHAT_BG.restore(o.textBackgroundOpacity());
		for (Map.Entry<SoundSource, Double> e : SOUND_SAVED.entrySet()) {
			o.getSoundSourceOptionInstance(e.getKey()).set(e.getValue());
		}
		SOUND_SAVED.clear();
	}

	private static void soundFilters(Minecraft mc, ModConfig c) {
		Set<SoundSource> want = new HashSet<>();
		if (on("soundfilters")) {
			switch (Math.floorMod(c.soundFilter, 4)) {
				case 0 -> {
					want.add(SoundSource.AMBIENT);
					want.add(SoundSource.WEATHER);
				}
				case 1 -> want.add(SoundSource.MUSIC);
				case 2 -> {
					want.add(SoundSource.HOSTILE);
					want.add(SoundSource.NEUTRAL);
				}
				default -> want.add(SoundSource.BLOCKS);
			}
		}
		for (SoundSource s : want) {
			OptionInstance<Double> opt = mc.options.getSoundSourceOptionInstance(s);
			SOUND_SAVED.putIfAbsent(s, opt.get());
			if (opt.get() != 0.0) {
				opt.set(0.0);
			}
		}
		SOUND_SAVED.entrySet().removeIf(e -> {
			if (want.contains(e.getKey())) {
				return false;
			}
			mc.options.getSoundSourceOptionInstance(e.getKey()).set(e.getValue());
			return true;
		});
	}

	private static void smoothCamera(Minecraft mc) {
		boolean want = on("camera");
		if (want != smoothApplied) {
			if (Refl.setBoolField(mc.options, want, "smoothCamera", "cinematicCamera")) {
				smoothApplied = want;
			} else if (want) {
				unsupported(mc, "camera", "Camera");
			}
		}
	}

	private static void timeChanger(Minecraft mc, ModConfig c) {
		if (!on("timechanger")) {
			return;
		}
		long time = TIMES[Math.floorMod(c.timeMode, TIMES.length)];
		Object data = mc.level.getLevelData();
		Object r = Refl.call(data, "setDayTime", time);
		if (r == Refl.FAIL) {
			r = Refl.call(mc.level, "setDayTime", time);
		}
		if (r == Refl.FAIL) {
			unsupported(mc, "timechanger", "Time Changer");
		}
	}

	private static void clearToasts(Minecraft mc) {
		Object manager = Refl.call(mc, "getToastManager");
		if (manager == Refl.FAIL) {
			manager = Refl.call(mc, "getToasts");
		}
		if (manager == Refl.FAIL || Refl.call(manager, "clear") == Refl.FAIL) {
			unsupported(mc, "toastcontrol", "Toast Control");
		}
	}

	private static void lootGlow(Minecraft mc) {
		boolean want = on("lootglow");
		if (!want && !glowApplied) {
			return;
		}
		if (tickCount % 10 != 0 && want) {
			return;
		}
		AABB box = mc.player.getBoundingBox().inflate(48.0);
		for (Entity e : mc.level.getEntities(mc.player, box, x -> x instanceof ItemEntity)) {
			if (Refl.call(e, "setSharedFlag", 6, want) == Refl.FAIL) {
				unsupported(mc, "lootglow", "Loot Glow");
				return;
			}
		}
		glowApplied = want;
	}

	private static final String[] GG_TRIGGERS = {"1st Killer -", "1st Place -", "Winner:", "WINNER!", "VICTORY!", "Game over!"};

	public static void onGameMessage(Component message) {
		if (!on("hypixel")) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.getCurrentServer() == null || !mc.getCurrentServer().ip.toLowerCase().contains("hypixel")) {
			return;
		}
		String text = message.getString();
		for (String trigger : GG_TRIGGERS) {
			if (text.contains(trigger)) {
				ggAtTick = tickCount + 30;
				return;
			}
		}
	}

	private static void autoGg(Minecraft mc) {
		if (ggAtTick >= 0 && tickCount >= ggAtTick) {
			ggAtTick = -1;
			if (mc.getConnection() != null && on("hypixel")) {
				mc.getConnection().sendChat("gg");
			}
		}
	}

	public static Component hideNick(Component in) {
		if (!on("nickhider") || in == null) {
			return in;
		}
		Minecraft mc = Minecraft.getInstance();
		String real = mc.getUser().getName();
		if (real == null || real.isEmpty() || !in.getString().contains(real)) {
			return in;
		}
		String fake = ModConfig.get().nickName;
		MutableComponent out = Component.empty();
		in.visit((style, text) -> {
			out.append(Component.literal(text.replace(real, fake)).withStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}
}