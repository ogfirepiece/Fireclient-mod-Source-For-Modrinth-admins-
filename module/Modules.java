package com.fireclient.mod.client.module;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.features.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class Modules {
	private static List<Module> all;

	private Modules() {
	}

	public static boolean flag(String id, boolean def) {
		Boolean v = ModConfig.get().flags.get(id);
		return v == null ? def : v;
	}

	public static void setFlag(String id, boolean value) {
		ModConfig.get().flags.put(id, value);
	}

	public static boolean isFavorite(String id) {
		return ModConfig.get().favorites.contains(id);
	}

	public static void toggleFavorite(String id) {
		List<String> f = ModConfig.get().favorites;
		if (!f.remove(id)) {
			f.add(id);
		}
	}

	private static Set<String> tags(String... t) {
		return new LinkedHashSet<>(List.of(t));
	}

	private static Module hud(HudElementType type, ItemLike icon, String... tags) {
		return hud(type, type.displayName, icon, tags);
	}

	private static Module hud(HudElementType type, String name, ItemLike icon, String... tags) {
		ModConfig cfg = ModConfig.get();
		return new Module("hud_" + type.name().toLowerCase(), name, icon, tags(tags), true,
				() -> cfg.el(type).enabled, v -> cfg.el(type).enabled = v, null);
	}

	private static Module flag(String id, String name, ItemLike icon, boolean def, List<Setting> options, String... tags) {
		return new Module(id, name, icon, tags(tags), true, () -> flag(id, def), v -> setFlag(id, v), options);
	}

	private static Module bound(String id, String name, ItemLike icon, BooleanSupplier get, Consumer<Boolean> set, String... tags) {
		return new Module(id, name, icon, tags(tags), true, get, set, null);
	}

	private static Module soon(String name, ItemLike icon, String... tags) {
		return new Module("soon_" + name.toLowerCase().replace(' ', '_'), name, icon, tags(tags), false, () -> false, v -> { }, null);
	}

	private static Setting yn(String name, java.util.function.Supplier<Integer> get, Consumer<Integer> set) {
		return Setting.choice(name, 2, get, set, i -> i == 1 ? "On" : "Off");
	}

	private static Setting pal(String name, java.util.function.Supplier<Integer> get, Consumer<Integer> set) {
		return Setting.choice(name, com.fireclient.mod.client.spotify.SpotifyFx.NAMES.length, get, set, i -> com.fireclient.mod.client.spotify.SpotifyFx.NAMES[i]);
	}

	private static List<Setting> opts(Setting... s) {
		return List.of(s);
	}

	public static synchronized List<Module> all() {
		if (all != null) {
			return all;
		}
		ModConfig c = ModConfig.get();
		List<Module> l = new ArrayList<>();

		l.add(bound("armor", "Armor Status", Items.IRON_CHESTPLATE, () -> c.el(HudElementType.ARMOR).enabled, v -> c.el(HudElementType.ARMOR).enabled = v, "HUD", "PvP"));
		l.add(hud(HudElementType.COMBO, Items.GOLDEN_SWORD, "HUD", "PvP"));
		l.add(hud(HudElementType.COMPASS, Items.COMPASS, "HUD"));
		l.add(hud(HudElementType.COORDS, Items.MAP, "HUD"));
		l.add(hud(HudElementType.CPS, Items.DIAMOND_SWORD, "HUD", "PvP"));
		l.add(hud(HudElementType.DEBUG, Items.COMMAND_BLOCK, "HUD"));
		l.add(hud(HudElementType.DIRECTION, Items.RECOVERY_COMPASS, "HUD"));
		l.add(hud(HudElementType.ELYTRA, "Elytras", Items.ELYTRA, "HUD"));
		l.add(hud(HudElementType.FPS, Items.REDSTONE, "HUD"));
		l.add(hud(HudElementType.HEARTS, Items.APPLE, "HUD", "PvP"));
		l.add(hud(HudElementType.MOUNT, "Horses", Items.SADDLE, "HUD"));
		l.add(hud(HudElementType.ITEMS, Items.ARROW, "HUD", "PvP"));
		l.add(hud(HudElementType.ITEMINFO, Items.NAME_TAG, "HUD"));
		l.add(hud(HudElementType.KEYSTROKES, Items.LEVER, "HUD", "PvP"));
		l.add(hud(HudElementType.MEMORY, Items.REPEATER, "HUD"));
		l.add(hud(HudElementType.MOBS, Items.ZOMBIE_HEAD, "HUD"));
		l.add(hud(HudElementType.MOUSE, Items.STONE_BUTTON, "HUD", "PvP"));
		l.add(hud(HudElementType.PACKS, Items.BOOK, "HUD"));
		l.add(hud(HudElementType.PING, Items.ENDER_PEARL, "HUD"));
		l.add(hud(HudElementType.PLAYTIME, Items.CLOCK, "HUD"));
		l.add(hud(HudElementType.POTIONS, Items.POTION, "HUD", "PvP"));
		l.add(hud(HudElementType.REACH, Items.STICK, "HUD", "PvP"));
		l.add(hud(HudElementType.SATURATION, Items.COOKED_BEEF, "HUD"));
		l.add(hud(HudElementType.SERVER, Items.OAK_SIGN, "HUD"));
		l.add(hud(HudElementType.SPEED, Items.SUGAR, "HUD"));
		l.add(hud(HudElementType.SPOTIFY, Items.MUSIC_DISC_CAT, "HUD"));
		l.add(hud(HudElementType.LYRICS, Items.JUKEBOX, "HUD"));
		l.add(hud(HudElementType.STOPWATCH, Items.CLOCK, "HUD"));
		l.add(hud(HudElementType.CLOCK, Items.CLOCK, "HUD"));
		l.add(flag("tnttimer", "TNT Timer", Items.TNT, false, null, "HUD", "PvP"));
		l.add(hud(HudElementType.TPS, Items.COMPARATOR, "HUD"));
		l.add(hud(HudElementType.INVENTORY, Items.CHEST, "HUD"));
		l.add(hud(HudElementType.UHC, Items.GOLDEN_APPLE, "HUD", "PvP"));

		l.add(flag("crosshair", "Custom Crosshair", Items.TARGET, false,
				opts(Setting.whole("Pixel size", 1, 4, () -> c.crosshairScale, v -> c.crosshairScale = v),
						Setting.choice("Color", com.fireclient.mod.client.features.CrosshairDesign.COLORS.length, () -> c.crosshairColor,
								v -> c.crosshairColor = v, i -> com.fireclient.mod.client.features.CrosshairDesign.COLOR_NAMES[i])), "HUD", "PvP"));
		l.add(flag("freelook", "Freelook", Items.ENDER_EYE, false, null, "PvP"));
		l.add(flag("hitbox", "Hitbox", Items.IRON_BARS, false, null, "PvP"));
		l.add(flag("itemdespawn", "Item Despawn", Items.CLOCK, false, null));
		l.add(flag("nofog", "No Fog", Items.GLASS, false, null));
		l.add(flag("waypoints", "Waypoints", Items.COMPASS, false, null));
		l.add(flag("damageindicator", "Damage Indicator", Items.REDSTONE, false, null, "PvP"));
		l.add(flag("hitindicator", "Hit Indicator", Items.IRON_SWORD, false, null, "PvP"));
		l.add(flag("jumpreset", "Jump Reset", Items.SLIME_BALL, false, null, "PvP"));
		l.add(flag("lowfire", "Low Fire", Items.BLAZE_POWDER, false,
				opts(Setting.decimal("How low the fire sits", 0.0F, 0.6F, 0.01F, 2, () -> c.lowFireOffset, v -> c.lowFireOffset = v)), "PvP"));
		l.add(flag("hats", "Hats", Items.LEATHER_HELMET, true,
				opts(Setting.decimal("Hat size", 0.5F, 2.0F, 0.05F, 2, () -> c.hatScale, v -> c.hatScale = v)), "Cosmetics"));
		l.add(flag("wings", "Wings", Items.ELYTRA, true, null, "Cosmetics"));
		l.add(flag("emotes", "Emotes", Items.ARMOR_STAND, true, null, "Cosmetics"));
		l.add(flag("pets", "Pets", Items.BONE, true, null, "Cosmetics"));
		l.add(flag("otherpets", "Other Players' Pets", Items.LEAD, true, null, "Cosmetics"));
		l.add(flag("showownname", "Show Own Nametag", Items.OAK_SIGN, false, null, "Cosmetics"));
		l.add(flag("nametagfx", "Nametag Effects", Items.NAME_TAG, true, null, "Cosmetics"));
		l.add(flag("screenshotchat", "Screenshot Buttons", Items.PAINTING, true, null, "HUD"));
		l.add(flag("customsky", "Custom Sky", Items.ENDER_EYE, false, null, "Cosmetics"));
		l.add(flag("discordrpc", "Discord RPC", Items.NOTE_BLOCK, true, null));
		l.add(flag("particlefilter", "Particle Filter", Items.FIREWORK_STAR, false,
				opts(yn("Hide explosions", () -> c.hideExplosions, v -> c.hideExplosions = v), yn("Hide totem", () -> c.hideTotem, v -> c.hideTotem = v),
						yn("Hide smoke", () -> c.hideSmoke, v -> c.hideSmoke = v), yn("Hide crit/hit", () -> c.hideHits, v -> c.hideHits = v)), "PvP"));
		l.add(flag("playeroutline", "Player Outline", Items.LEATHER_CHESTPLATE, false,
				opts(yn("Outline yourself", () -> c.outlineSelf, v -> c.outlineSelf = v), yn("Outline others", () -> c.outlineOthers, v -> c.outlineOthers = v),
						Setting.whole("Range (blocks)", 20, 35, () -> c.outlineRange, v -> c.outlineRange = v),
						pal("Color", () -> c.outlineColor, v -> c.outlineColor = v)), "PvP"));
		l.add(flag("glowtargets", "Glow Targets", Items.GLOWSTONE_DUST, false,
				opts(yn("Glow yourself", () -> c.glowSelf, v -> c.glowSelf = v), yn("Glow all players", () -> c.glowPlayers, v -> c.glowPlayers = v),
						yn("Glow your target", () -> c.glowTarget, v -> c.glowTarget = v), pal("Color", () -> c.glowColor, v -> c.glowColor = v)), "PvP"));
		l.add(flag("handglow", "Glow Hands", Items.TORCH, false,
				opts(Setting.whole("Intensity %", 10, 100, () -> c.handGlowIntensity, v -> c.handGlowIntensity = v),
						Setting.whole("Size %", 50, 150, () -> c.handGlowSize, v -> c.handGlowSize = v),
						yn("Glow off hand", () -> c.handGlowOffhand, v -> c.handGlowOffhand = v), pal("Color", () -> c.handGlowColor, v -> c.handGlowColor = v)), "PvP"));
		l.add(flag("lowshield", "Low Shield", Items.SHIELD, false,
				opts(Setting.decimal("How low the shield sits", 0.0F, 0.4F, 0.01F, 2, () -> c.lowShieldOffset, v -> c.lowShieldOffset = v)), "PvP"));
		l.add(flag("lowitems", "Low Items", Items.STICK, false,
				opts(Setting.decimal("Item size", 0.4F, 1.0F, 0.01F, 2, () -> c.lowItemsScale, v -> c.lowItemsScale = v)), "PvP"));
		l.add(flag("dropprevention", "Drop Prevention", Items.HOPPER, false, null, "PvP"));
		l.add(bound("shield", "Shield Status", Items.SHIELD, () -> c.shieldStatus, v -> c.shieldStatus = v, "PvP"));
		l.add(flag("shieldfix", "Shield Fix", Items.SHIELD, true, null, "PvP"));
		l.add(flag("togglesprint", "Toggle Sprint", Items.LEATHER_BOOTS, false, null, "PvP"));
		l.add(new Module("zoom", "Zoom", Items.SPYGLASS, tags("PvP"), true, () -> c.zoomEnabled, v -> c.zoomEnabled = v,
				opts(Setting.whole("Zoom FOV (lower = closer)", 30, 60, () -> c.zoomFov, v -> c.zoomFov = v))));

		l.add(flag("hidebossbar", "Hide Boss Bar", Items.DRAGON_HEAD, false, null));
		l.add(flag("brightness", "Brightness", Items.SUNFLOWER, false, null));
		l.add(flag("camera", "Camera", Items.SPYGLASS, false, null));
		l.add(flag("customchat", "Custom Chat", Items.WRITABLE_BOOK, false,
				opts(Setting.choice("Chat size", 3, () -> c.chatPreset, v -> c.chatPreset = v, Features::chatName))));
		l.add(flag("darkmode", "Dark Mode", Items.INK_SAC, false, null));
		l.add(flag("deathinfo", "Death Info", Items.SKELETON_SKULL, false, null));
		l.add(flag("fov", "FOV Changer", Items.ENDER_EYE, false,
				opts(Setting.whole("FOV", 30, 110, () -> c.fovValue, v -> c.fovValue = v))));
		l.add(flag("hypixel", "Hypixel", Items.GOLDEN_APPLE, false, null, "Hypixel"));
		l.add(bound("inventory", "Inventory", Items.CHEST, () -> c.inventoryMod, v -> c.inventoryMod = v));
		l.add(bound("itemphysics", "Item Physic", Items.HOPPER, () -> c.itemPhysics, v -> c.itemPhysics = v));
		l.add(flag("lightoverlay", "Light Level Overlay", Items.GLOWSTONE, false, null));
		l.add(flag("lootglow", "Loot Glow", Items.BEACON, false, null));
		l.add(flag("nametags", "Nametags", Items.NAME_TAG, true, null));
		l.add(flag("nickhider", "Nick Hider", Items.PLAYER_HEAD, false,
				opts(Setting.choice("Shown as", NICKS.length, Modules::nickIndex, Modules::setNick, i -> NICKS[i]))));
		l.add(flag("reconnect", "Reconnect", Items.LEAD, false, null));
		l.add(flag("shulkertooltips", "Shulker Tooltips", Items.SHULKER_BOX, false, null));
		l.add(flag("containerpeek", "Container Preview", Items.CHEST, false, null));
		l.add(flag("soundfilters", "Sound Filters", Items.JUKEBOX, false,
				opts(Setting.choice("Muted sounds", 4, () -> c.soundFilter, v -> c.soundFilter = v, Features::sound))));
		l.add(flag("subtitles", "Subtitles", Items.PAPER, false, null));
		l.add(bound("tablist", "Tablist", Items.PAPER, () -> c.animateTab, v -> c.animateTab = v));
		l.add(flag("timechanger", "Time Changer", Items.DAYLIGHT_DETECTOR, false,
				opts(Setting.choice("Time of day", 5, () -> c.timeMode, v -> c.timeMode = v, Features::timeName))));
		l.add(flag("titletweaker", "Title Tweaker", Items.OAK_SIGN, false, null));
		l.add(flag("toastcontrol", "Toast Control", Items.BELL, false, null));
		l.add(flag("tooltips", "Tooltips", Items.NAME_TAG, false, null));
		l.add(flag("uiscaling", "UI Scaling", Items.SPYGLASS, false,
				opts(Setting.whole("GUI scale", 1, 4, () -> c.uiScale, v -> c.uiScale = v))));
		l.add(bound("hidehelmet", "Hide Helmet", Items.LEATHER_HELMET, () -> c.hideHelmet, v -> c.hideHelmet = v));
		l.add(bound("hidechest", "Hide Chestplate", Items.LEATHER_CHESTPLATE, () -> c.hideChest, v -> c.hideChest = v));
		l.add(bound("hidelegs", "Hide Leggings", Items.LEATHER_LEGGINGS, () -> c.hideLegs, v -> c.hideLegs = v));
		l.add(bound("hideboots", "Hide Boots", Items.LEATHER_BOOTS, () -> c.hideBoots, v -> c.hideBoots = v));

		l.sort(Comparator.comparing((Module m) -> m.name.toLowerCase(java.util.Locale.ROOT)));

		List<Module> soon = new ArrayList<>();
		soon.add(soon("Color Saturation", Items.PAINTING));
		l.addAll(soon);
		all = l;
		return l;
	}

	public static int implementedCount() {
		int n = 0;
		for (Module m : all()) {
			if (m.implemented) {
				n++;
			}
		}
		return n;
	}

	private static final String[] NICKS = {"Player", "Steve", "Alex", "Hidden", "Fire"};

	private static int nickIndex() {
		String now = ModConfig.get().nickName;
		for (int k = 0; k < NICKS.length; k++) {
			if (NICKS[k].equals(now)) {
				return k;
			}
		}
		return 0;
	}

	private static void setNick(int i) {
		ModConfig.get().nickName = NICKS[Math.max(0, Math.min(NICKS.length - 1, i))];
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		ModConfig c = ModConfig.get();
		if (flag("togglesprint", false) && !mc.options.toggleSprint().get()) {
			mc.options.toggleSprint().set(true);
		}
		if (flag("fov", false) && mc.options.fov().get().intValue() != c.fovValue ) {
			mc.options.fov().set(c.fovValue);
		}
	}
}