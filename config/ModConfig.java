package com.fireclient.mod.client.config;

import com.fireclient.mod.FireClientMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModConfig {
	public static final int SETUP_VERSION = 3;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance;

	public static final class ElementCfg {
		public boolean enabled = true;

		public float x;
		public float y;
		public float scale = 1.0F;

		public void reset(HudElementType type) {
			x = type.defX;
			y = type.defY;
			scale = 1.0F;
		}
	}

	public int setupVersion = 0;

	public boolean hudEnabled = true;

	public boolean combineInfo = false;
	public boolean hudBackground = true;
	public boolean hudShadow = true;

	public Map<String, ElementCfg> elements = new LinkedHashMap<>();

	public boolean confirmDisconnect = false;

	public boolean menuSounds = true;

	public boolean shieldStatus = false;

	public boolean itemPhysics = false;

	public boolean inventoryMod = false;

	public List<Integer> lockedSlots = new ArrayList<>();
	public boolean hideHelmet = false;
	public boolean hideChest = false;
	public boolean hideLegs = false;
	public boolean hideBoots = false;

	public boolean chatTimestamps = false;

	public Map<String, String> profiles = new LinkedHashMap<>();

	private static final class Snapshot {
		Map<String, ElementCfg> elements;
		boolean combineInfo;
		boolean hudBackground;
		boolean hudShadow;
		boolean hudEnabled;
	}

	public boolean hasProfile(int slot) {
		return profiles != null && profiles.containsKey(String.valueOf(slot));
	}

	public void saveProfile(int slot) {
		Snapshot snap = new Snapshot();
		snap.elements = elements;
		snap.combineInfo = combineInfo;
		snap.hudBackground = hudBackground;
		snap.hudShadow = hudShadow;
		snap.hudEnabled = hudEnabled;
		if (profiles == null) {
			profiles = new LinkedHashMap<>();
		}
		profiles.put(String.valueOf(slot), GSON.toJson(snap));
		save();
	}

	public boolean loadProfile(int slot) {
		if (!hasProfile(slot)) {
			return false;
		}
		try {
			Snapshot snap = GSON.fromJson(profiles.get(String.valueOf(slot)), Snapshot.class);
			if (snap == null || snap.elements == null) {
				return false;
			}
			elements = snap.elements;
			combineInfo = snap.combineInfo;
			hudBackground = snap.hudBackground;
			hudShadow = snap.hudShadow;
			hudEnabled = snap.hudEnabled;
			clamp();
			save();
			return true;
		} catch (RuntimeException e) {
			FireClientMod.LOGGER.warn("Could not load profile {}", slot, e);
			return false;
		}
	}

	public String firenetUrl = "https://firenet.bonto.run";

	public boolean firenetDevAuth = false;

	public Map<String, Boolean> flags = new LinkedHashMap<>();

	public List<String> favorites = new ArrayList<>();

	public boolean customTitle = true;
	public int crosshairSize = 6;

	public String crosshairGrid = "";
	public int crosshairColor = 0;
	public int crosshairScale = 2;
	public int fovValue = 90;
	public String timeChanger = "off";

	public int timeMode = 0;

	public int uiScale = 2;

	public int soundFilter = 0;

	public int chatPreset = 1;

	public String nickName = "Player";

	public float lowShieldOffset = 0.12F;
	public float lowItemsScale = 0.7F;

	public String fxWing = "";
	public String fxNameEffect = "";
	public int fxNameC1 = 0xFFAA00;
	public int fxNameC2 = 0xFF5555;

	public String spotifyClientId = "";
	public String spotifyRefresh = "";
	public boolean spotifyParticles = true;
	public boolean spotifySky = true;
	public int spotifySkyColor = 7;
	public int spotifyParticleColor = 1;
	public int spotifyBarColor = 0;

	public int lyricsOffsetMs = 0;
	public Map<String, Integer> lyricsSongOffsets = new LinkedHashMap<>();

	public boolean lyricsKaraoke = true;

	public int lyricsEnter = 0;

	public int lyricsExit = 0;

	public int lyricsHudColor = 1;

	public String discordAppId = "";

	public int hideExplosions = 1;
	public int hideTotem = 0;
	public int hideSmoke = 1;
	public int hideHits = 0;

	public int outlineSelf = 0;
	public int outlineOthers = 1;
	public int outlineColor = 3;
	public int outlineRange = 25;

	public int phoneNotifPos = 0;
	public boolean phoneDnd = false;
	public boolean phoneAcceptCalls = true;

	public boolean phoneDocked = false;

	public int phoneHudPos = 0;

	public int phoneHudSize = 1;

	public java.util.List<String> callLog = new java.util.ArrayList<>();
	public int glowSelf = 0;
	public int glowPlayers = 0;
	public int glowTarget = 1;
	public int glowColor = 0;

	public int handGlowColor = 3;
	public int handGlowIntensity = 60;
	public int handGlowSize = 100;
	public int handGlowOffhand = 1;

	public float hatScale = 1.0F;

	public String petType = "";
	public int petColor1 = -1;
	public int petColor2 = -1;
	public String petHat = "";
	public int petHatColor = 0xD42A2A;
	public int petScale = 100;
	public int petPerch = 0;
	public boolean petXmas = true;
	public String skyId = "";
	public int skyOpacity = 80;
	public int skyPanels = 2;

	public float lowFireOffset = 0.28F;

	public Map<String, String> claimDays = new LinkedHashMap<>();

	public Map<String, String> wheelWeeks = new LinkedHashMap<>();

	public static final class Waypoint {
		public String name = "Waypoint";
		public double x;
		public double y;
		public double z;

		public String dim = "";
		public int color = 0xFFFF6A1A;
	}

	public List<Waypoint> waypoints = new ArrayList<>();

	public int theme = 0;

	public float zoomStart = 0.45F;

	public boolean animateTab = true;

	public boolean zoomEnabled = true;

	public int zoomFov = 30;

	public ElementCfg el(HudElementType type) {
		if (elements == null) {
			elements = new LinkedHashMap<>();
		}
		return elements.computeIfAbsent(type.name(), key -> {
			ElementCfg cfg = new ElementCfg();
			cfg.enabled = type.defEnabled;
			cfg.reset(type);
			return cfg;
		});
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("fireclient-mod.json");
	}

	public static ModConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static ModConfig load() {
		Path path = file();
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
				if (loaded != null) {
					loaded.clamp();
					return loaded;
				}
			} catch (IOException | RuntimeException e) {
				FireClientMod.LOGGER.warn("Could not read config, using defaults", e);
			}
		}
		ModConfig fresh = new ModConfig();
		fresh.clamp();
		return fresh;
	}

	public static void save() {
		ModConfig cfg = get();
		cfg.clamp();
		try (Writer writer = Files.newBufferedWriter(file())) {
			GSON.toJson(cfg, writer);
		} catch (IOException e) {
			FireClientMod.LOGGER.warn("Could not save config", e);
		}
	}

	private void clamp() {
		if (flags == null) {
			flags = new LinkedHashMap<>();
		}
		if (favorites == null) {
			favorites = new ArrayList<>();
		}
		if (firenetUrl == null || firenetUrl.isBlank() || firenetUrl.contains("localhost")) {
			firenetUrl = "https://firenet.bonto.run";
		}
		if (callLog == null) {
			callLog = new java.util.ArrayList<>();
		}
		phoneNotifPos = Math.max(0, Math.min(3, phoneNotifPos));
		phoneHudPos = Math.max(0, Math.min(3, phoneHudPos));
		phoneHudSize = Math.max(0, Math.min(2, phoneHudSize));
		if (claimDays == null) {
			claimDays = new LinkedHashMap<>();
		}
		if (wheelWeeks == null) {
			wheelWeeks = new LinkedHashMap<>();
		}
		if (lockedSlots == null) {
			lockedSlots = new ArrayList<>();
		}
		zoomFov = Math.max(30, Math.min(60, zoomFov));
		timeMode = Math.max(0, Math.min(4, timeMode));
		uiScale = Math.max(1, Math.min(4, uiScale));
		soundFilter = Math.max(0, Math.min(3, soundFilter));
		chatPreset = Math.max(0, Math.min(2, chatPreset));
		lowShieldOffset = Math.max(0.0F, Math.min(0.4F, lowShieldOffset));
		lowItemsScale = Math.max(0.4F, Math.min(1.0F, lowItemsScale));
		spotifySkyColor = Math.max(0, Math.min(7, spotifySkyColor));
		spotifyParticleColor = Math.max(0, Math.min(7, spotifyParticleColor));
		spotifyBarColor = Math.max(0, Math.min(7, spotifyBarColor));
		lyricsOffsetMs = Math.max(-5000, Math.min(5000, lyricsOffsetMs));
		lyricsEnter = Math.max(0, Math.min(2, lyricsEnter));
		lyricsExit = Math.max(0, Math.min(2, lyricsExit));
		lyricsHudColor = Math.max(0, Math.min(7, lyricsHudColor));
		if (lyricsSongOffsets == null) {
			lyricsSongOffsets = new LinkedHashMap<>();
		}
		while (lyricsSongOffsets.size() > 200) {
			lyricsSongOffsets.remove(lyricsSongOffsets.keySet().iterator().next());
		}
		outlineColor = Math.max(0, Math.min(7, outlineColor));
		outlineRange = Math.max(20, Math.min(35, outlineRange));
		glowColor = Math.max(0, Math.min(7, glowColor));
		handGlowColor = Math.max(0, Math.min(7, handGlowColor));
		handGlowIntensity = Math.max(10, Math.min(100, handGlowIntensity));
		handGlowSize = Math.max(50, Math.min(150, handGlowSize));
		hatScale = Math.max(0.5F, Math.min(2.0F, hatScale));
		petScale = Math.max(50, Math.min(200, petScale));
		petPerch = Math.max(0, Math.min(3, petPerch));
		if (petType == null) {
			petType = "";
		}
		if (petHat == null) {
			petHat = "";
		}
		skyOpacity = Math.max(10, Math.min(100, skyOpacity));
		skyPanels = Math.max(1, Math.min(4, skyPanels));
		if (discordAppId == null) {
			discordAppId = "";
		}
		if (skyId == null) {
			skyId = "";
		}
		if (spotifyClientId == null) {
			spotifyClientId = "";
		}
		if (spotifyRefresh == null) {
			spotifyRefresh = "";
		}
		lowFireOffset = Math.max(0.0F, Math.min(0.6F, lowFireOffset));
		if (nickName == null || nickName.isBlank()) {
			nickName = "Player";
		}
		for (HudElementType type : HudElementType.values()) {
			ElementCfg cfg = el(type);
			cfg.scale = Math.max(0.5F, Math.min(2.5F, cfg.scale));
			cfg.x = Math.max(0.0F, Math.min(1.0F, cfg.x));
			cfg.y = Math.max(0.0F, Math.min(1.0F, cfg.y));
		}
	}
}