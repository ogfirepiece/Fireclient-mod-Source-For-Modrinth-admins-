package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.ui.FireIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatFx {
	private ChatFx() {
	}

	private static Map<String, UUID> candidates(Minecraft mc) {
		Map<String, UUID> out = new LinkedHashMap<>();
		if (mc.player != null) {
			out.put(mc.getUser().getName(), mc.player.getUUID());
		}
		if (mc.getConnection() != null) {
			for (String key : FireNet.fireFx.keySet()) {
				try {
					UUID id = UUID.fromString(key.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
					PlayerInfo info = mc.getConnection().getPlayerInfo(id);
					if (info != null && info.getProfile() != null && info.getProfile().name() != null) {
						out.putIfAbsent(info.getProfile().name(), id);
					}
				} catch (RuntimeException ignored) {
				}
			}
		}
		return out;
	}

	public static Component decorate(Component in) {
		try {
			if (in == null || !Modules.flag("nametags", true)) {
				return in;
			}
			Minecraft mc = Minecraft.getInstance();
			String all = in.getString();
			if (all.isEmpty() || all.contains("")) {
				return in;
			}
			Map<String, UUID> names = candidates(mc);
			Map<String, Pattern> hits = new LinkedHashMap<>();
			for (String n : names.keySet()) {
				Pattern p = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(n) + "(?![A-Za-z0-9_])");
				if (p.matcher(all).find()) {
					hits.put(n, p);
				}
			}
			if (hits.isEmpty()) {
				return in;
			}
			Map<String, Boolean> done = new LinkedHashMap<>();
			MutableComponent out = Component.empty();
			in.visit((style, text) -> {
				String rest = text;
				while (!rest.isEmpty()) {
					int bestAt = -1;
					int bestEnd = -1;
					String bestName = null;
					for (Map.Entry<String, Pattern> e : hits.entrySet()) {
						if (done.containsKey(e.getKey())) {
							continue;
						}
						Matcher m = e.getValue().matcher(rest);
						if (m.find() && (bestAt < 0 || m.start() < bestAt)) {
							bestAt = m.start();
							bestEnd = m.end();
							bestName = e.getKey();
						}
					}
					if (bestName == null) {
						out.append(Component.literal(rest).withStyle(style));
						break;
					}
					if (bestAt > 0) {
						out.append(Component.literal(rest.substring(0, bestAt)).withStyle(style));
					}
					done.put(bestName, true);
					UUID id = names.get(bestName);
					boolean self = mc.player != null && id.equals(mc.player.getUUID());
					Component plain = Component.literal(bestName).withStyle(style);
					NameFx.Look look = NameFx.lookFor(id, self);
					if (look != null) {
						Component colored = NameFx.apply(plain, look);
						out.append(FireIcon.append(colored, NameFx.iconColor(look, bestName.length())));
					} else {
						out.append(FireIcon.append(plain));
					}
					rest = rest.substring(bestEnd);
				}
				return Optional.empty();
			}, Style.EMPTY);
			return out;
		} catch (RuntimeException e) {
			return in;
		}
	}
}
