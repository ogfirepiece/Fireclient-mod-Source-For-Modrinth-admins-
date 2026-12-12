package com.fireclient.mod.client.spotify;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.overlay.Project;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SpotifyFx {
	public static final int[] PALETTE = {0xFF1ED760, 0xFFFFFFFF, 0xFFFF6A1A, 0xFFFF7EB6, 0xFF40D0FF, 0xFFB388FF, 0xFFFFE066, 0};
	public static final String[] NAMES = {"Green", "White", "Orange", "Pink", "Cyan", "Purple", "Yellow", "Rainbow"};
	public static final String[] ENTER_NAMES = {"Word by word", "Fade", "Rise"};
	public static final String[] EXIT_NAMES = {"Fade", "Float up", "Drift"};

	private static final Random RND = new Random();
	private static final List<Sky> SKY = new ArrayList<>();
	private static final List<Word> PENDING = new ArrayList<>();
	private static final List<Word> PARTS = new ArrayList<>();
	private static String lastTrack = "";
	private static int lastLine = -2;

	private SpotifyFx() {
	}

	private static final class Sky {
		Lyrics.Line line;
		long born;
		long life;
		double x;
		double y;
		double z;
		double facing;
		double azimuth;
		List<List<Integer>> rows;
		int[] widths;
	}

	private static final double K = 0.55;
	private static final int ROW_MAX = 84;
	private static final int ROW_H = 11;

	private static final class Word {
		String text;
		long at;
		long born;
		long life;
		double x;
		double y;
		double z;
		double vx;
		double vy;
		double vz;
		float phase;
	}

	public static int color(int index, float shift) {
		int i = Math.max(0, Math.min(PALETTE.length - 1, index));
		if (PALETTE[i] != 0) {
			return PALETTE[i];
		}
		float h = ((System.currentTimeMillis() % 6000L) / 6000F + shift) % 1F;
		return 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.65F, 1F) & 0xFFFFFF;
	}

	public static int alpha(int argb, float a) {
		int out = Math.round((argb >>> 24) * Math.max(0F, Math.min(1F, a)));
		return (out << 24) | (argb & 0xFFFFFF);
	}

	public static int lerpColor(int a, int b, float t) {
		t = Math.max(0F, Math.min(1F, t));
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	public static float ease(float t) {
		t = Math.max(0F, Math.min(1F, t));
		return t * t * (3F - 2F * t);
	}

	public static int karaoke(int base, Lyrics.Word w, long pos, boolean on, float[] out) {
		if (!on) {
			out[0] = 1F;
			return base;
		}
		float f = w.fill(pos);
		out[0] = 0.42F + 0.58F * Math.min(1F, f * 4F);
		float flash = f > 0F && f < 1F ? (float) Math.sin(f * Math.PI) : 0F;
		return lerpColor(base, 0xFFFFFFFF, flash * 0.7F);
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		ModConfig cfg = ModConfig.get();
		if (!cfg.el(HudElementType.SPOTIFY).enabled || (!cfg.spotifySky && !cfg.spotifyParticles)) {
			SKY.clear();
			PENDING.clear();
			PARTS.clear();
			return;
		}
		long now = System.currentTimeMillis();
		if (mc.player != null && Spotify.playing && !Spotify.lyrics.isEmpty()) {
			follow(mc, cfg, now);
		}
		if (SKY.isEmpty() && PARTS.isEmpty() && PENDING.isEmpty()) {
			return;
		}
		if (!Project.begin(mc, true)) {
			return;
		}
		if (cfg.spotifySky) {
			drawSky(g, mc, cfg, now);
		}
		if (cfg.spotifyParticles) {
			drawParticles(g, mc, cfg, now);
		}
	}

	private static void follow(Minecraft mc, ModConfig cfg, long now) {
		if (!Spotify.trackId.equals(lastTrack)) {
			lastTrack = Spotify.trackId;
			lastLine = -2;
			SKY.clear();
			PENDING.clear();
		}
		Lyrics ly = Spotify.lyrics;
		long pos = Spotify.lyricsPos();
		int idx = ly.indexAt(pos);
		if (idx == lastLine) {
			return;
		}
		boolean jumped = lastLine >= 0 && Math.abs(idx - lastLine) > 1;
		lastLine = idx;
		if (idx < 0 || jumped && pos - ly.lines.get(idx).start() > 2500) {
			return;
		}
		Lyrics.Line line = ly.lines.get(idx);
		if (line.blank()) {
			return;
		}
		long span = Math.max(1200L, Math.min(7000L, line.end() - line.start()));
		if (cfg.spotifySky) {
			Sky s = new Sky();
			s.line = line;
			s.born = now;
			s.life = span + 1800L;
			double yawDeg = mc.player.getYRot();

			for (int tries = 0; tries < 12; tries++) {
				boolean free = true;
				for (Sky o : SKY) {
					double d = Math.abs(((o.azimuth - yawDeg + 540.0) % 360.0) - 180.0);
					if (d < 55.0) {
						free = false;
						break;
					}
				}
				if (free) {
					break;
				}
				yawDeg += 62.0;
			}
			s.azimuth = yawDeg;
			double yaw = Math.toRadians(yawDeg);
			double pitch = Math.toRadians(-(30.0 + (SKY.size() % 2) * 9.0));
			double d = 40.0;
			double ex = mc.player.getX();
			double ey = mc.player.getEyeY();
			double ez = mc.player.getZ();
			s.x = ex - Math.sin(yaw) * Math.cos(pitch) * d;
			s.y = ey - Math.sin(pitch) * d;
			s.z = ez + Math.cos(yaw) * Math.cos(pitch) * d;

			s.facing = Math.atan2(-(s.x - ex), s.z - ez);
			SKY.add(s);
			while (SKY.size() > 3) {
				SKY.remove(0);
			}
		}
		if (cfg.spotifyParticles) {
			for (Lyrics.Word lw : line.words()) {
				Word w = new Word();
				w.text = lw.text();

				w.at = now + Math.max(0L, lw.start() - pos);
				w.life = 3200L + RND.nextInt(900);
				double ang = RND.nextDouble() * Math.PI * 2;
				double r = 1.8 + RND.nextDouble() * 3.0;
				w.x = mc.player.getX() + Math.cos(ang) * r;
				w.z = mc.player.getZ() + Math.sin(ang) * r;
				w.y = mc.player.getY() + 0.2 + RND.nextDouble() * 2.2;
				w.vx = (RND.nextDouble() - 0.5) * 0.15;
				w.vz = (RND.nextDouble() - 0.5) * 0.15;
				w.vy = 0.25 + RND.nextDouble() * 0.25;
				w.phase = RND.nextFloat() * 6.28F;
				PENDING.add(w);
			}
			while (PENDING.size() > 60) {
				PENDING.remove(0);
			}
		}
	}

	private static double[] pt(Sky s, double rx, double rz, double u, double v) {
		return Project.to(s.x + rx * u * K, s.y - v * K, s.z + rz * u * K);
	}

	private static void layout(Minecraft mc, Sky s) {
		s.rows = new ArrayList<>();
		List<Lyrics.Word> ws = s.line.words();
		List<Integer> cur = new ArrayList<>();
		StringBuilder text = new StringBuilder();
		List<String> rowText = new ArrayList<>();
		for (int i = 0; i < ws.size(); i++) {
			String w = ws.get(i).text();
			String next = text.length() == 0 ? w : text + " " + w;
			if (!cur.isEmpty() && mc.font.width(next) > ROW_MAX) {
				s.rows.add(cur);
				rowText.add(text.toString());
				cur = new ArrayList<>();
				text = new StringBuilder(w);
			} else {
				text = new StringBuilder(next);
			}
			cur.add(i);
		}
		if (!cur.isEmpty()) {
			s.rows.add(cur);
			rowText.add(text.toString());
		}
		s.widths = new int[s.rows.size()];
		for (int i = 0; i < s.widths.length; i++) {
			s.widths[i] = mc.font.width(rowText.get(i));
		}
	}

	private static void drawSky(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg, long now) {
		SKY.removeIf(s -> now - s.born > s.life);
		long pos = Spotify.lyricsPos();
		int enter = cfg.lyricsEnter;
		int exit = cfg.lyricsExit;
		float[] kb = new float[1];
		for (int n = 0; n < SKY.size(); n++) {
			Sky s = SKY.get(n);
			if (s.rows == null) {
				layout(mc, s);
			}
			long ms = now - s.born;
			float outT = ease((ms - (s.life - 1000L)) / 1000F);
			float al = ease(ms / (enter == 0 ? 400F : 900F)) * (1F - outT);
			if (al <= 0.02F) {
				continue;
			}

			float dx = exit == 2 ? outT * 16F : 0F;
			float dy = (enter == 2 ? (1F - ease(ms / 900F)) * 10F : 0F) - (exit == 1 ? outT * 12F : 0F);
			double rx = -Math.cos(s.facing);
			double rz = -Math.sin(s.facing);
			int total = s.rows.size() * ROW_H;
			int space = mc.font.width(" ");
			List<Lyrics.Word> ws = s.line.words();
			for (int r = 0; r < s.rows.size(); r++) {
				int rw = Math.max(8, s.widths[r]);
				double v0 = r * ROW_H - total / 2.0;
				double[] o = pt(s, rx, rz, -rw / 2.0, v0);
				double[] xa = pt(s, rx, rz, rw / 2.0, v0);
				double[] ya = pt(s, rx, rz, -rw / 2.0, v0 + 9.0);
				if (o == null || xa == null || ya == null) {
					continue;
				}
				double ax = (xa[0] - o[0]) / rw;
				double ay = (xa[1] - o[1]) / rw;
				double bx = (ya[0] - o[0]) / 9.0;
				double by = (ya[1] - o[1]) / 9.0;
				if (Math.abs(ax) + Math.abs(ay) < 0.04 || Math.abs(ax) + Math.abs(ay) > 12.0) {
					continue;
				}
				g.pose().pushMatrix();
				g.pose().mul(new org.joml.Matrix3x2f((float) ax, (float) ay, (float) bx, (float) by, (float) o[0], (float) o[1]));
				g.pose().translate(dx, dy);
				int cursor = 0;
				for (int wi : s.rows.get(r)) {
					Lyrics.Word w = ws.get(wi);
					float in = enter == 0 ? ease((ms - 250L - wi * 140L) / 600F) : 1F;
					int base = color(cfg.spotifySkyColor, wi * 0.06F + n * 0.1F);
					int col = karaoke(base, w, pos, cfg.lyricsKaraoke, kb);
					float f = w.fill(pos);
					int bounce = cfg.lyricsKaraoke && f > 0F && f < 1F ? -Math.round((float) Math.sin(f * Math.PI) * 2F) : 0;
					if (in > 0.02F) {
						int y = Math.round((1F - in) * 4F) + bounce;
						g.text(mc.font, w.text(), cursor, y, alpha(col, al * in * kb[0]), true);
					}
					cursor += mc.font.width(w.text()) + space;
				}
				g.pose().popMatrix();
			}
		}
	}

	private static void drawParticles(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg, long now) {
		for (int i = PENDING.size() - 1; i >= 0; i--) {
			Word w = PENDING.get(i);
			if (now >= w.at) {
				w.born = now;
				PARTS.add(w);
				PENDING.remove(i);
			}
		}
		while (PARTS.size() > 90) {
			PARTS.remove(0);
		}
		PARTS.removeIf(w -> now - w.born > w.life);
		int n = 0;
		for (Word w : PARTS) {
			double t = (now - w.born) / 1000.0;
			double x = w.x + w.vx * t + Math.sin(t * 1.6 + w.phase) * 0.25;
			double y = w.y + w.vy * t;
			double z = w.z + w.vz * t + Math.cos(t * 1.4 + w.phase) * 0.25;
			long ms = now - w.born;
			float al = ease(ms / 350F) * (1F - ease((ms - (w.life - 900L)) / 900F));
			double[] p = Project.to(x, y, z);
			if (p == null || al <= 0.02F) {
				continue;
			}
			double scale = Math.max(0.4, Math.min(3.0, Project.pixelsPerBlock(p[2]) * 0.38 / 9.0));
			int col = alpha(color(cfg.spotifyParticleColor, (n++) * 0.05F), al);
			g.pose().pushMatrix();
			g.pose().translate((float) p[0], (float) p[1]);
			g.pose().scale((float) scale, (float) scale);
			g.text(mc.font, w.text, -mc.font.width(w.text) / 2, -4, col, true);
			g.pose().popMatrix();
		}
	}
}
