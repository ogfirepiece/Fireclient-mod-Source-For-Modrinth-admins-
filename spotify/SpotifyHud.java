package com.fireclient.mod.client.spotify;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.hud.HudLayout;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class SpotifyHud {
	public static final int W = 172;
	public static final int H = 44;
	private static float anim;
	private static long last;

	private SpotifyHud() {
	}

	public static HudLayout.Size size() {
		return new HudLayout.Size(W, H);
	}

	public static boolean shows(boolean editing) {
		return editing || anim > 0.01F || Spotify.visible();
	}

	private static int a(int argb, float alpha) {
		int base = argb >>> 24;
		int out = Math.round(base * Math.max(0F, Math.min(1F, alpha)));
		return (out << 24) | (argb & 0xFFFFFF);
	}

	private static String fit(Font font, String s, int max) {
		if (font.width(s) <= max) {
			return s;
		}
		String t = s;
		while (t.length() > 1 && font.width(t + "...") > max) {
			t = t.substring(0, t.length() - 1);
		}
		return t + "...";
	}

	public static void draw(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg, boolean editing) {
		long now = System.currentTimeMillis();
		float dt = last == 0 ? 0F : Math.min(0.1F, (now - last) / 1000F);
		last = now;
		float target = editing || Spotify.visible() ? 1F : 0F;
		anim += (target - anim) * Math.min(1F, dt * 9F);
		if (Math.abs(target - anim) < 0.005F) {
			anim = target;
		}
		if (anim <= 0.01F) {
			return;
		}
		float al = anim;
		float slide = (1F - al) * (1F - al) * -26F;
		g.pose().pushMatrix();
		g.pose().translate(slide, 0F);

		boolean demo = editing && !Spotify.hasTrack();
		String title = demo ? "Song name" : Spotify.title;
		String artist = demo ? "Artist" : Spotify.artist;
		long dur = demo ? 215_000L : Spotify.durationMs;
		long pos = demo ? 80_000L : Spotify.progress();
		int accent = SpotifyFx.color(cfg.spotifyBarColor, 0F);

		g.fill(0, 0, W, H, a(0xDD0E1116, al));
		g.fill(0, 0, 2, H, a(accent, al));
		g.outline(0, 0, W, H, a(0xFF262A33, al));

		Identifier art = Spotify.art;
		if (art != null && !demo) {
			g.blit(RenderPipelines.GUI_TEXTURED, art, 6, 5, 0.0F, 0.0F, 34, 34, 64, 64, 64, 64, a(0xFFFFFFFF, al));
		} else {
			g.fill(6, 5, 40, 39, a(0xFF1B1F27, al));
			FireUi.textScaled(g, mc.font, "♪", 17, 14, 2.0F, a(accent, al), false);
		}

		int tx = 47;
		int tw = W - tx - 6;
		g.text(mc.font, fit(mc.font, title, tw), tx, 7, a(0xFFFFFFFF, al), false);
		g.text(mc.font, fit(mc.font, artist, tw), tx, 18, a(0xFF9AA0AA, al), false);

		int by = 30;
		g.fill(tx, by, tx + tw, by + 3, a(0xFF2A2F3A, al));
		float frac = dur > 0 ? Math.max(0F, Math.min(1F, pos / (float) dur)) : 0F;
		int fw = Math.round(tw * frac);
		g.fill(tx, by, tx + fw, by + 3, a(accent, al));
		g.fill(tx + fw - 1, by - 1, tx + fw + 2, by + 4, a(0xFFFFFFFF, al));

		String left = Spotify.mmss(pos);
		String right = Spotify.mmss(dur);
		FireUi.textScaled(g, mc.font, left, tx, 35, 0.75F, a(0xFF9AA0AA, al), false);
		FireUi.textScaled(g, mc.font, right, tx + tw - Math.round(mc.font.width(right) * 0.75F), 35, 0.75F, a(0xFF9AA0AA, al), false);
		g.pose().popMatrix();
	}
}
