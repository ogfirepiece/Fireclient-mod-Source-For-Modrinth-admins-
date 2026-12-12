package com.fireclient.mod.client.features;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.module.Modules;
import net.minecraft.client.Minecraft;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class LowFirePack {
	private static final String FILE = "FireClient-LowFire-Blocks.zip";
	private static final String ID = "file/" + FILE;
	private static Boolean last;

	private LowFirePack() {
	}

	public static void tick(Minecraft mc) {
		boolean want = Modules.flag("lowfire", false);
		if (last == null) {
			last = want;
			if (want) {
				apply(mc, true);
			}
			return;
		}
		if (want != last) {
			last = want;
			apply(mc, want);
		}
	}

	private static void apply(Minecraft mc, boolean on) {
		try {
			Path dir = mc.gameDirectory.toPath().resolve("resourcepacks");
			if (on) {
				Files.createDirectories(dir);
				try (InputStream in = LowFirePack.class.getResourceAsStream("/fireclient_lowfire_pack.zip")) {
					if (in == null) {
						return;
					}
					Files.copy(in, dir.resolve(FILE), StandardCopyOption.REPLACE_EXISTING);
				}
			}
			Object repo = Refl.call(mc, "getResourcePackRepository");
			if (repo == Refl.FAIL) {
				return;
			}
			Refl.call(repo, "reload");
			Object sel = Refl.call(repo, "getSelectedIds");
			List<String> ids = new ArrayList<>();
			if (sel instanceof Collection<?> c) {
				for (Object o : c) {
					ids.add(String.valueOf(o));
				}
			}
			if (on) {
				Object avail = Refl.call(repo, "isAvailable", ID);
				if (avail instanceof Boolean b && !b) {
					return;
				}
				if (ids.contains(ID)) {
					return;
				}
				ids.add(ID);
			} else if (!ids.remove(ID)) {
				return;
			}
			Refl.call(repo, "setSelected", ids);
			Refl.call(mc.options, "updateResourcePacks", repo);
			Refl.call(mc, "reloadResourcePacks");
		} catch (Exception e) {
			FireClientMod.LOGGER.warn("Low Fire pack could not be switched", e);
		}
	}
}
