package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.spotify.Spotify;
import com.fireclient.mod.client.spotify.SpotifyFx;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SpotifyScreen extends FireScreen {
	private final Screen parent;
	private EditBox clientId;
	private int px;
	private int py;
	private int pw;
	private int ph;

	public SpotifyScreen(Screen parent) {
		super("Spotify");
		this.parent = parent;
	}

	@Override
	protected void init() {
		pw = Math.min(400, this.width - 16);
		ph = Math.min(this.height - 12, 384);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		clientId = new EditBox(this.font, px + 12, py + 92, pw - 24 - 80, 18, Component.literal("Client ID"));
		clientId.setHint(Component.literal("Spotify Client ID"));
		clientId.setMaxLength(64);
		String saved = ModConfig.get().spotifyClientId;
		clientId.setValue(saved == null ? "" : saved);
		this.addRenderableWidget(clientId);
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, px, py, pw, ph);
	}

	private void swatches(GuiGraphicsExtractor g, int y, String label, int current, java.util.function.IntConsumer set) {
		g.text(this.font, label, px + 12, y + 3, 0xFFB8BEC9, false);
		int x0 = px + 110;
		for (int i = 0; i < SpotifyFx.PALETTE.length; i++) {
			int x = x0 + i * 20;
			int c = SpotifyFx.color(i, 0F);
			g.fill(x, y, x + 14, y + 14, c);
			if (i == current) {
				g.outline(x - 2, y - 2, 18, 18, 0xFFFFFFFF);
			}
			int idx = i;
			hit(x, y, 14, 14, () -> set.accept(idx));
		}
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		ModConfig cfg = ModConfig.get();
		g.text(this.font, "Spotify", px + 12, py + 10, FireUi.TEXT, true);
		int gray = 0xFF8A8F99;
		g.text(this.font, "1. Open developer.spotify.com/dashboard and create an app.", px + 12, py + 26, gray, false);
		g.text(this.font, "2. Add this Redirect URI to the app, then paste its Client ID:", px + 12, py + 38, gray, false);
		g.text(this.font, Spotify.REDIRECT, px + 12, py + 52, FireUi.ACCENT_SOFT, false);
		btn(g, px + pw - 12 - 70, py + 48, 70, 16, "Copy", false, () -> {
			this.minecraft.keyboardHandler.setClipboard(Spotify.REDIRECT);
			showToast("Redirect URI copied");
		});
		g.text(this.font, "3. Add your Spotify account under User Management in that app.", px + 12, py + 68, gray, false);
		g.text(this.font, "Client ID", px + 12, py + 80, FireUi.ACCENT_SOFT, false);
		btn(g, px + pw - 12 - 72, py + 91, 72, 20, Spotify.connected ? "Reconnect" : "Connect", true, () -> {
			cfg.spotifyClientId = clientId.getValue().trim();
			ModConfig.save();
			String url = Spotify.beginLogin(cfg.spotifyClientId);
			if (url != null) {
				Spotify.openBrowser(url);
				showToast("Browser opened. Link also copied.");
			}
		});

		int sy = py + 118;
		btn(g, px + pw - 12 - 90, sy - 3, 90, 16, "Disconnect", false, () -> {
			Spotify.disconnect();
			showToast("Disconnected");
		});
		String st = "Status: " + Spotify.status;
		int sc = Spotify.connected && Spotify.status.startsWith("Connected") ? 0xFF1ED760 : 0xFFE0A050;
		String first = clip(st, pw - 24 - 96);
		g.text(this.font, first, px + 12, sy, sc, false);
		int extra = 0;
		if (first.length() < st.length()) {
			g.text(this.font, clip(st.substring(first.length()).trim(), pw - 24 - 96), px + 12, sy + 12, sc, false);
			extra = 12;
		}
		if (Spotify.hasTrack()) {
			g.text(this.font, clip(Spotify.title + " - " + Spotify.artist, pw - 24), px + 12, sy + 12 + extra, FireUi.TEXT, false);
			g.text(this.font, Spotify.lyrics.isEmpty() ? "No synced lyrics found for this song" : Spotify.lyrics.size() + " lyric lines loaded", px + 12, sy + 24 + extra, gray, false);
		}
		int ty = sy + 42 + extra;
		btn(g, px + 12, ty, 130, 18, "Lyric particles: " + (cfg.spotifyParticles ? "ON" : "OFF"), cfg.spotifyParticles, () -> cfg.spotifyParticles = !cfg.spotifyParticles);
		btn(g, px + 150, ty, 130, 18, "Sky lyrics: " + (cfg.spotifySky ? "ON" : "OFF"), cfg.spotifySky, () -> cfg.spotifySky = !cfg.spotifySky);
		swatches(g, ty + 28, "Sky lyrics color", cfg.spotifySkyColor, i -> cfg.spotifySkyColor = i);
		swatches(g, ty + 50, "Particle color", cfg.spotifyParticleColor, i -> cfg.spotifyParticleColor = i);
		swatches(g, ty + 72, "Bar color", cfg.spotifyBarColor, i -> cfg.spotifyBarColor = i);
		swatches(g, ty + 94, "Screen lyrics color", cfg.lyricsHudColor, i -> cfg.lyricsHudColor = i);

		int ry = ty + 118;
		btn(g, px + 12, ry, 118, 18, "Karaoke: " + (cfg.lyricsKaraoke ? "ON" : "OFF"), cfg.lyricsKaraoke, () -> cfg.lyricsKaraoke = !cfg.lyricsKaraoke);
		btn(g, px + 136, ry, 118, 18, "In: " + SpotifyFx.ENTER_NAMES[cfg.lyricsEnter], false, () -> cfg.lyricsEnter = (cfg.lyricsEnter + 1) % SpotifyFx.ENTER_NAMES.length);
		btn(g, px + 260, ry, 118, 18, "Out: " + SpotifyFx.EXIT_NAMES[cfg.lyricsExit], false, () -> cfg.lyricsExit = (cfg.lyricsExit + 1) % SpotifyFx.EXIT_NAMES.length);

		int oy = ty + 144;
		int off = Spotify.songOffset();
		g.text(this.font, "This song: " + (off > 0 ? "+" : "") + off + " ms", px + 12, oy + 5, FireUi.TEXT, false);
		int[] steps = {-100, -10, 10, 100};
		int bx = px + pw - 12 - (steps.length * 36 + 40);
		for (int step : steps) {
			btn(g, bx, oy, 32, 18, (step > 0 ? "+" : "") + step, false, () -> Spotify.shiftSong(step));
			bx += 36;
		}
		btn(g, bx, oy, 36, 18, "Reset", false, () -> Spotify.shiftSong(0));
		g.text(this.font, "+ makes the lyrics come earlier, - later. Saved for each song.", px + 12, oy + 24, gray, false);
		g.text(this.font, "Move the bar and the screen lyrics in the HUD editor. Turn them on in the HUD list.", px + 12, oy + 36, gray, false);

		int by = py + ph - 26;
		btn(g, px + pw - 12 - 70, by, 70, 18, "Done", true, this::onClose);
	}

	private String clip(String s, int max) {
		String t = s;
		while (t.length() > 1 && this.font.width(t) > max) {
			t = t.substring(0, t.length() - 1);
		}
		return t;
	}

	@Override
	public void onClose() {
		ModConfig.get().spotifyClientId = clientId.getValue().trim();
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
