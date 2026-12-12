package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.net.FireNet;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Cosmetics {
	private static final Map<String, Identifier> READY = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
	private static int tick;

	private Cosmetics() {
	}

	public static Identifier texture(String id) {
		if (id == null) {
			return null;
		}
		Identifier ready = READY.get(id);
		if (ready != null) {
			return ready;
		}
		if (LOADING.add(id)) {
			Thread t = new Thread(() -> {
				try {
					byte[] png = FireNet.download("/cosmetics/" + id + ".png");
					Minecraft mc = Minecraft.getInstance();
					mc.execute(() -> {
						try {
							NativeImage image = NativeImage.read(png);
							Identifier tex = FireClientMod.id("cosmetic/" + id);
							DynamicTexture dt = new DynamicTexture(() -> "fireclient cosmetic " + id, image);
							mc.getTextureManager().register(tex, dt);
							READY.put(id, tex);
						} catch (Exception e) {
							FireClientMod.LOGGER.warn("Bad cosmetic texture {}", id, e);
						}
					});
				} catch (Exception e) {
					LOADING.remove(id);
				}
			}, "FireNet-cosmetic");
			t.setDaemon(true);
			t.start();
		}
		return null;
	}

	public static Identifier skyTexture(String id) {
		if (id == null || id.isBlank()) {
			return null;
		}
		String key = "sky/" + id;
		Identifier ready = READY.get(key);
		if (ready != null) {
			return ready;
		}
		if (LOADING.add(key)) {
			Thread t = new Thread(() -> {
				try {
					byte[] png = FireNet.download("/skies/" + id + ".png");
					Minecraft mc = Minecraft.getInstance();
					mc.execute(() -> {
						try {
							NativeImage image = NativeImage.read(png);
							Identifier tex = FireClientMod.id("sky_" + id.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]", "_"));
							mc.getTextureManager().register(tex, new DynamicTexture(() -> "fireclient sky " + id, image));
							READY.put(key, tex);
						} catch (Exception e) {
							FireClientMod.LOGGER.warn("Bad sky texture {}", id, e);
						}
					});
				} catch (Exception e) {
					LOADING.remove(key);
				}
			}, "FireNet-sky");
			t.setDaemon(true);
			t.start();
		}
		return null;
	}

	public static String hatId(UUID uuid) {
		boolean self = uuid.toString().replace("-", "").equals(FireNet.myUuid());
		if (!allowed(self, "showhats")) {
			return null;
		}
		if (self) {
			return FireNet.myHat;
		}
		FireNet.Profile p = user(uuid);
		return p == null ? null : p.hat();
	}

	private static FireNet.Profile user(UUID uuid) {
		return FireNet.fireUsers.get(uuid.toString().replace("-", ""));
	}

	public static boolean usesFireClient(UUID uuid) {
		return isSelf(uuid) || user(uuid) != null;
	}

	private static boolean isSelf(UUID uuid) {
		Minecraft mc = Minecraft.getInstance();
		return uuid != null && mc.getUser() != null && uuid.equals(mc.getUser().getProfileId());
	}

	private static boolean allowed(boolean self, String flag) {
		return com.fireclient.mod.client.module.Modules.flag(flag, true)
				&& (self || !com.fireclient.mod.client.module.Modules.flag("owncosmetics", false));
	}

	public static Identifier capeFor(UUID uuid) {
		boolean self = uuid.toString().replace("-", "").equals(FireNet.myUuid());
		if (!allowed(self, "showcapes")) {
			return null;
		}
		if (uuid.toString().replace("-", "").equals(FireNet.myUuid())) {
			return texture(FireNet.myCape);
		}
		FireNet.Profile p = user(uuid);
		return p == null ? null : texture(p.cape());
	}

	public static Identifier shieldFor(Player player) {
		String uuid = player.getUUID().toString().replace("-", "");
		if (uuid.equals(FireNet.myUuid())) {
			return texture(FireNet.myShield);
		}
		FireNet.Profile p = FireNet.fireUsers.get(uuid);
		return p == null ? null : texture(p.shield());
	}

	public static String shieldId(Player player) {
		boolean self = player.getUUID().toString().replace("-", "").equals(FireNet.myUuid());
		if (!allowed(self, "showshields")) {
			return null;
		}
		String uuid = player.getUUID().toString().replace("-", "");
		if (uuid.equals(FireNet.myUuid())) {
			return FireNet.myShield;
		}
		FireNet.Profile p = FireNet.fireUsers.get(uuid);
		return p == null ? null : p.shield();
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || ++tick % 30 != 0) {
			return;
		}
		Set<UUID> ids = new LinkedHashSet<>();
		for (AbstractClientPlayer p : mc.level.players()) {
			ids.add(p.getUUID());
		}

		if (mc.getConnection() != null) {
			for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
				if (info.getProfile() != null) {
					ids.add(info.getProfile().id());
				}
			}
		}
		FireNet.lookup(new ArrayList<>(ids));
	}
}
