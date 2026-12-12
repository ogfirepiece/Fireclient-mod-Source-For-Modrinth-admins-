package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.FireClientMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class CosmeticAssets {
	public record Entry(String id, String name) {
	}

	private static final String JAR_ROOT = "/assets/fireclient/cosmetics/";

	private CosmeticAssets() {
	}

	private static File diskRoot() {
		return new File(FabricLoader.getInstance().getGameDir().toFile(), "fireclient/cosmetics");
	}

	public static byte[] read(String path) {
		try {
			File f = new File(diskRoot(), path);
			if (f.isFile()) {
				return Files.readAllBytes(f.toPath());
			}
		} catch (IOException | RuntimeException ignored) {
		}
		try (InputStream in = CosmeticAssets.class.getResourceAsStream(JAR_ROOT + path)) {
			return in == null ? null : in.readAllBytes();
		} catch (IOException e) {
			return null;
		}
	}

	public static JsonObject json(String path) {
		byte[] b = read(path);
		if (b == null) {
			return null;
		}
		try {
			JsonElement e = JsonParser.parseString(new String(b, StandardCharsets.UTF_8));
			return e.isJsonObject() ? e.getAsJsonObject() : null;
		} catch (RuntimeException e) {
			FireClientMod.LOGGER.warn("Bad JSON in cosmetics file {}", path, e);
			return null;
		}
	}

	public static List<Entry> list(String kind) {
		List<Entry> out = new ArrayList<>();
		JsonObject index = json("index.json");
		if (index != null && index.has(kind) && index.get(kind).isJsonArray()) {
			JsonArray arr = index.getAsJsonArray(kind);
			for (JsonElement e : arr) {
				if (e.isJsonObject() && e.getAsJsonObject().has("id")) {
					JsonObject o = e.getAsJsonObject();
					String id = o.get("id").getAsString();
					out.add(new Entry(id, o.has("name") ? o.get("name").getAsString() : id));
				}
			}
		}
		File dir = new File(diskRoot(), kind);
		File[] files = dir.listFiles();
		if (files != null) {
			java.util.Arrays.sort(files);
			for (File f : files) {
				String id = null;
				if (kind.equals("wings") && f.isDirectory()) {
					id = f.getName();
				} else if (kind.equals("emotes") && f.getName().endsWith(".animation.json")) {
					id = f.getName().substring(0, f.getName().length() - ".animation.json".length());
				}
				if (id != null) {
					final String fid = id;
					if (out.stream().noneMatch(x -> x.id().equals(fid))) {
						out.add(new Entry(id, id));
					}
				}
			}
		}
		return out;
	}

	public static Identifier texture(String path, String name) {
		byte[] png = read(path);
		if (png == null) {
			return null;
		}
		try (ByteArrayInputStream in = new ByteArrayInputStream(png)) {
			NativeImage image = NativeImage.read(in);
			Identifier tex = FireClientMod.id("fx/" + name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]", "_"));
			Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(() -> "fireclient fx " + name, image));
			return tex;
		} catch (IOException | RuntimeException e) {
			FireClientMod.LOGGER.warn("Bad cosmetics texture {}", path, e);
			return null;
		}
	}
}
