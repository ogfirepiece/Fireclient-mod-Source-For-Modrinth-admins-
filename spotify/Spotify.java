package com.fireclient.mod.client.spotify;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class Spotify {
	public static final String REDIRECT = "http://127.0.0.1:8888/callback";
	private static final String SCOPES = "user-read-currently-playing user-read-playback-state";
	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	private static final ScheduledExecutorService EXEC = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "FireClient-Spotify");
		t.setDaemon(true);
		return t;
	});
	private static final SecureRandom RANDOM = new SecureRandom();

	public static volatile String status = "Not connected";
	public static volatile boolean connected;
	public static volatile String trackId = "";
	public static volatile String title = "";
	public static volatile String artist = "";
	public static volatile long durationMs;
	public static volatile boolean playing;
	public static volatile long lastPlayingAt;
	public static volatile Lyrics lyrics = Lyrics.EMPTY;
	public static volatile Identifier art;

	private static volatile long progressAtFetch;
	private static volatile long fetchedAt;
	private static volatile String accessToken = "";
	private static volatile long accessExpires;
	private static volatile long retryAt;
	private static volatile String artUrl = "";
	private static volatile boolean started;
	private static volatile ServerSocket loginServer;
	private static Identifier artId;
	private static int artCounter;

	private Spotify() {
	}

	public static synchronized void start() {
		if (started) {
			return;
		}
		started = true;
		ModConfig cfg = ModConfig.get();
		if (cfg.spotifyRefresh != null && !cfg.spotifyRefresh.isBlank()) {
			status = "Connecting...";
		}
		EXEC.scheduleWithFixedDelay(() -> {
			try {
				poll();
			} catch (Exception e) {
				status = "Spotify error: " + e.getClass().getSimpleName();
			}
		}, 2, 2, TimeUnit.SECONDS);
	}

	public static long progress() {
		long p = progressAtFetch + (playing ? System.currentTimeMillis() - fetchedAt : 0L);
		return durationMs > 0 ? Math.min(p, durationMs) : p;
	}

	public static long lyricsPos() {
		return progress() + ModConfig.get().lyricsOffsetMs + songOffset();
	}

	public static int songOffset() {
		Integer v = ModConfig.get().lyricsSongOffsets.get(trackId);
		return v == null ? 0 : v;
	}

	public static void shiftSong(int deltaMs) {
		if (trackId.isEmpty()) {
			return;
		}
		ModConfig cfg = ModConfig.get();
		int v = deltaMs == 0 ? 0 : Math.max(-5000, Math.min(5000, songOffset() + deltaMs));
		if (v == 0) {
			cfg.lyricsSongOffsets.remove(trackId);
		} else {
			cfg.lyricsSongOffsets.put(trackId, v);
		}
		ModConfig.save();
	}

	private static boolean active() {
		ModConfig c = ModConfig.get();
		return c.el(HudElementType.SPOTIFY).enabled || c.el(HudElementType.LYRICS).enabled;
	}

	public static boolean hasTrack() {
		return !title.isEmpty();
	}

	public static boolean visible() {
		return hasTrack() && (playing || System.currentTimeMillis() - lastPlayingAt < 15_000L);
	}

	public static synchronized String beginLogin(String clientId) {
		if (clientId == null || clientId.isBlank()) {
			status = "Paste your Spotify Client ID first";
			return null;
		}
		final String id = clientId.trim();
		try {
			ServerSocket old = loginServer;
			if (old != null) {
				old.close();
			}
			ServerSocket server = new ServerSocket(8888, 1, InetAddress.getLoopbackAddress());
			server.setSoTimeout(300_000);
			loginServer = server;
			String verifier = random(64);
			String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
					MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
			String state = random(16);
			Thread t = new Thread(() -> awaitCallback(server, id, verifier, state), "FireClient-SpotifyLogin");
			t.setDaemon(true);
			t.start();
			status = "Waiting for you to accept in the browser...";
			return "https://accounts.spotify.com/authorize?response_type=code&client_id=" + enc(id)
					+ "&scope=" + enc(SCOPES) + "&redirect_uri=" + enc(REDIRECT)
					+ "&code_challenge_method=S256&code_challenge=" + challenge + "&state=" + state;
		} catch (IOException e) {
			status = "Port 8888 is busy, close the other program using it";
			return null;
		} catch (Exception e) {
			status = "Login failed: " + e.getClass().getSimpleName();
			return null;
		}
	}

	private static void awaitCallback(ServerSocket server, String clientId, String verifier, String state) {
		try (Socket s = server.accept()) {
			s.setSoTimeout(5000);
			BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.US_ASCII));
			String request = in.readLine();
			String line;
			while ((line = in.readLine()) != null && !line.isEmpty()) {
			}
			String code = null;
			String back = null;
			String error = null;
			if (request != null && request.contains("?")) {
				String q = request.substring(request.indexOf('?') + 1, request.lastIndexOf(' ') > 0 ? request.lastIndexOf(' ') : request.length());
				for (String pair : q.split("&")) {
					int eq = pair.indexOf('=');
					if (eq < 0) {
						continue;
					}
					String k = pair.substring(0, eq);
					String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
					switch (k) {
						case "code" -> code = v;
						case "state" -> back = v;
						case "error" -> error = v;
						default -> {
						}
					}
				}
			}
			boolean ok = code != null && state.equals(back);
			String html = ok ? "<h2>Spotify connected to FireClient.</h2><p>You can close this tab and go back to Minecraft.</p>"
					: "<h2>Spotify login failed.</h2><p>" + (error != null ? error : "Try again from FireClient.") + "</p>";
			byte[] body = ("<html><body style=\"font-family:sans-serif;background:#121212;color:#fff;padding:40px\">" + html + "</body></html>").getBytes(StandardCharsets.UTF_8);
			OutputStream out = s.getOutputStream();
			out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
			out.write(body);
			out.flush();
			if (ok) {
				exchange("grant_type=authorization_code&code=" + enc(code) + "&redirect_uri=" + enc(REDIRECT)
						+ "&client_id=" + enc(clientId) + "&code_verifier=" + enc(verifier));
			} else {
				status = "Spotify login was cancelled";
			}
		} catch (Exception e) {
			status = "Spotify login timed out";
		} finally {
			try {
				server.close();
			} catch (IOException ignored) {
			}
		}
	}

	public static void disconnect() {
		ModConfig cfg = ModConfig.get();
		cfg.spotifyRefresh = "";
		ModConfig.save();
		accessToken = "";
		connected = false;
		playing = false;
		title = "";
		artist = "";
		trackId = "";
		lyrics = Lyrics.EMPTY;
		status = "Not connected";
	}

	private static boolean exchange(String form) throws IOException, InterruptedException {
		HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
				.timeout(Duration.ofSeconds(10))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
		if (res.statusCode() != 200) {
			if (res.statusCode() == 400 || res.statusCode() == 401) {
				status = "Spotify login rejected (check the Client ID and the Redirect URI)";
			} else {
				status = "Spotify login failed (HTTP " + res.statusCode() + ")";
			}
			return false;
		}
		JsonObject o = GSON.fromJson(res.body(), JsonObject.class);
		accessToken = o.get("access_token").getAsString();
		accessExpires = System.currentTimeMillis() + o.get("expires_in").getAsLong() * 1000L - 60_000L;
		if (o.has("refresh_token")) {
			ModConfig.get().spotifyRefresh = o.get("refresh_token").getAsString();
			ModConfig.save();
		}
		connected = true;
		status = "Connected";
		return true;
	}

	private static boolean ensureToken() throws IOException, InterruptedException {
		if (!accessToken.isEmpty() && System.currentTimeMillis() < accessExpires) {
			return true;
		}
		ModConfig cfg = ModConfig.get();
		if (cfg.spotifyRefresh == null || cfg.spotifyRefresh.isBlank() || cfg.spotifyClientId == null || cfg.spotifyClientId.isBlank()) {
			connected = false;
			return false;
		}
		return exchange("grant_type=refresh_token&refresh_token=" + enc(cfg.spotifyRefresh) + "&client_id=" + enc(cfg.spotifyClientId.trim()));
	}

	private static volatile long demoUntil;

	private static boolean isWin() {
		return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
	}

	private static final String WIN_SCRIPT = String.join("\n", new String[] {
			"[Console]::OutputEncoding = [System.Text.Encoding]::UTF8",
			"Add-Type -AssemblyName System.Runtime.WindowsRuntime",
			"$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
			"Function Await($op, $type) { $m = $asTask.MakeGenericMethod($type); $t = $m.Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }",
			"[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null",
			"$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])",
			"$s = $mgr.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1",
			"if (-not $s) { 'off'; exit }",
			"$p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])",
			"$t = $s.GetTimelineProperties()",
			"$i = $s.GetPlaybackInfo()",
			"$pos = $t.Position.TotalSeconds",
			"if ($i.PlaybackStatus -eq 'Playing') { $pos += ([DateTimeOffset]::UtcNow - $t.LastUpdatedTime).TotalSeconds }",
			"$c = [Globalization.CultureInfo]::InvariantCulture",
			"$dur = [int64]$t.EndTime.TotalMilliseconds",
			"$out = @($p.Title, $p.Title, $p.Artist, $p.AlbumTitle, $dur.ToString($c), ([double]$pos).ToString($c), [string]$i.PlaybackStatus, '') -join \"`t\"",
			"$out"
	});

	private static boolean isMac() {
		return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac");
	}

	private static void poll() throws IOException, InterruptedException {
		long now = System.currentTimeMillis();
		if (demoUntil != 0) {
			if (now < demoUntil) {
				return;
			}
			demoUntil = 0;
			playing = false;
			trackId = "";
			title = "";
			artist = "";
			lyrics = Lyrics.EMPTY;
			art = null;
		}
		if (!active()) {
			return;
		}
		boolean ok = false;
		ModConfig cfg = ModConfig.get();
		boolean login = cfg.spotifyRefresh != null && !cfg.spotifyRefresh.isBlank() && cfg.spotifyClientId != null && !cfg.spotifyClientId.isBlank();
		if (login && now >= retryAt) {
			ok = pollApi();
		}
		if (!ok && (isMac() || isWin())) {
			pollLocal();
		}
	}

	public static void demo() {
		long now = System.currentTimeMillis();
		ModConfig.get().el(HudElementType.SPOTIFY).enabled = true;
		demoUntil = now + 75_000L;
		trackId = "demo";
		title = "Fire Test Song";
		artist = "FireClient";
		durationMs = 75_000L;
		progressAtFetch = 0L;
		fetchedAt = now;
		playing = true;
		lastPlayingAt = now;
		art = null;
		String[] words = {"Feel the fire in the sky", "Words are floating all around", "Colors dancing through the night",
				"Every beat lights up the ground", "Sing it loud and let it burn", "Watch the lyrics fly",
				"FireClient never sleeps", "Hold on to this moment", "Sparks are rising high"};
		StringBuilder lrc = new StringBuilder();
		for (int i = 0; i < words.length; i++) {
			lrc.append(String.format(java.util.Locale.ROOT, "[%02d:%05.2f] %s%n", (3000 + i * 7000) / 60000, ((3000 + i * 7000) % 60000) / 1000.0, words[i]));
		}
		lyrics = Lyrics.parse(lrc.toString(), 75_000L, "demo");
		status = "Connected (demo song)";
		connected = true;
	}

	private static final String LOCAL_SCRIPT = "if application \"Spotify\" is running then\n"
			+ "tell application \"Spotify\"\n"
			+ "if player state is stopped then return \"stopped\"\n"
			+ "set t to current track\n"
			+ "set u to \"\"\n"
			+ "try\n set u to artwork url of t\n end try\n"
			+ "return (spotify url of t) & tab & (name of t) & tab & (artist of t) & tab & (album of t) & tab & (duration of t) & tab & (player position) & tab & (player state as string) & tab & u\n"
			+ "end tell\n"
			+ "else\n return \"off\"\n end if";

	private static void pollLocal() {
		try {
			Process p;
			if (isWin()) {
				String enc = Base64.getEncoder().encodeToString(WIN_SCRIPT.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
				String root = System.getenv("SystemRoot");
				String exe = root == null ? "powershell" : root + "\\System32\\WindowsPowerShell\\v1.0\\powershell.exe";
				p = new ProcessBuilder(exe, "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-EncodedCommand", enc).redirectErrorStream(true).start();
			} else {
				p = new ProcessBuilder("osascript", "-e", LOCAL_SCRIPT).redirectErrorStream(true).start();
			}
			String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
			if (!p.waitFor(6, TimeUnit.SECONDS)) {
				p.destroyForcibly();
				return;
			}
			String[] f = out.split("\t", -1);
			if (f.length < 7) {
				playing = false;
				status = out.equals("off") ? "Open the Spotify app on this computer" : out.equals("stopped") ? "Connected (Spotify app, nothing is playing)"
						: "Spotify app: " + (out.length() > 70 ? out.substring(0, 70) : out);
				return;
			}
			try {
				Double.parseDouble(f[4].replace(',', '.'));
				Double.parseDouble(f[5].replace(',', '.'));
			} catch (NumberFormatException nfe) {
				status = "Spotify app: unexpected answer: " + (out.length() > 90 ? out.substring(0, 90) : out).replace('\n', ' ');
				return;
			}
			long dur = (long) Double.parseDouble(f[4].replace(',', '.'));
			long pos = (long) (Double.parseDouble(f[5].replace(',', '.')) * 1000.0);
			if (dur > 0 && dur < 10_000L) {
				dur *= 1000L;
			}
			String id = f[0].isBlank() ? f[1] : f[0];
			progressAtFetch = pos;
			fetchedAt = System.currentTimeMillis();
			durationMs = dur;
			playing = f[6].toLowerCase(java.util.Locale.ROOT).contains("playing");
			if (playing) {
				lastPlayingAt = fetchedAt;
			}
			status = "Connected (Spotify app)";
			connected = true;
			if (!id.equals(trackId)) {
				newTrack(id, f[1], f[2], f[3], f.length > 7 ? f[7].trim() : "");
			}
		} catch (Exception e) {
			status = isWin() ? "Spotify app read failed: " + e.getClass().getSimpleName() + " " + String.valueOf(e.getMessage()) : "Could not read the Spotify app (allow Automation for Java/Minecraft in macOS settings)";
		}
	}

	private static boolean pollApi() throws IOException, InterruptedException {
		if (!active() || System.currentTimeMillis() < retryAt) {
			return false;
		}
		if (!ensureToken()) {
			return false;
		}
		HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/currently-playing?additional_types=track,episode"))
				.timeout(Duration.ofSeconds(8)).header("Authorization", "Bearer " + accessToken).GET().build(), HttpResponse.BodyHandlers.ofString());
		int code = res.statusCode();
		if (code == 204) {
			playing = false;
			status = "Connected (nothing is playing)";
			return true;
		}
		if (code == 401) {
			accessToken = "";
			return false;
		}
		if (code == 429) {
			long wait = res.headers().firstValueAsLong("Retry-After").orElse(10L);
			retryAt = System.currentTimeMillis() + wait * 1000L;
			return false;
		}
		if (code == 403) {
			String why = "";
			try {
				JsonObject eo = GSON.fromJson(res.body(), JsonObject.class);
				if (eo != null && eo.has("error")) {
					JsonElement er = eo.get("error");
					why = er.isJsonObject() && er.getAsJsonObject().has("message") ? er.getAsJsonObject().get("message").getAsString() : er.getAsString();
				}
			} catch (Exception ignored) {
				why = res.body() == null ? "" : res.body();
			}
			status = "Spotify 403: " + (why.isBlank() ? "no access" : why);
			accessToken = "";
			retryAt = System.currentTimeMillis() + 15_000L;
			return false;
		}
		if (code != 200) {
			status = "Spotify error (HTTP " + code + ")";
			return false;
		}
		JsonObject o = GSON.fromJson(res.body(), JsonObject.class);
		JsonElement itemEl = o.get("item");
		if (itemEl == null || itemEl.isJsonNull()) {
			playing = false;
			return true;
		}
		JsonObject item = itemEl.getAsJsonObject();
		String id = item.has("id") && !item.get("id").isJsonNull() ? item.get("id").getAsString() : item.get("name").getAsString();
		boolean isPlaying = o.has("is_playing") && o.get("is_playing").getAsBoolean();
		long progress = o.has("progress_ms") && !o.get("progress_ms").isJsonNull() ? o.get("progress_ms").getAsLong() : 0L;
		progressAtFetch = progress;
		fetchedAt = System.currentTimeMillis();
		durationMs = item.has("duration_ms") ? item.get("duration_ms").getAsLong() : 0L;
		playing = isPlaying;
		if (isPlaying) {
			lastPlayingAt = fetchedAt;
		}
		status = "Connected";
		connected = true;
		if (!id.equals(trackId)) {
			String name = item.get("name").getAsString();
			String by = "";
			String album = "";
			JsonArray images = null;
			if (item.has("artists") && item.get("artists").isJsonArray()) {
				StringBuilder sb = new StringBuilder();
				for (JsonElement a : item.getAsJsonArray("artists")) {
					if (sb.length() > 0) {
						sb.append(", ");
					}
					sb.append(a.getAsJsonObject().get("name").getAsString());
				}
				by = sb.toString();
			} else if (item.has("show") && item.get("show").isJsonObject()) {
				by = item.getAsJsonObject("show").get("name").getAsString();
			}
			if (item.has("album") && item.get("album").isJsonObject()) {
				JsonObject al = item.getAsJsonObject("album");
				album = al.has("name") ? al.get("name").getAsString() : "";
				images = al.has("images") ? al.getAsJsonArray("images") : null;
			} else if (item.has("images") && item.get("images").isJsonArray()) {
				images = item.getAsJsonArray("images");
			}
			String au = "";
			if (images != null && images.size() > 0) {
				au = images.get(images.size() - 1).getAsJsonObject().get("url").getAsString();
			}
			newTrack(id, name, by, album, au);
		}
		return true;
	}

	private static void newTrack(String id, String name, String by, String album, String art64) {
		trackId = id;
		title = name;
		artist = by;
		lyrics = Lyrics.EMPTY;
		artUrl = art64 == null ? "" : art64;
		final String fa = by;
		final String fn = name;
		final String falbum = album;
		final long dur = durationMs;
		final String fid = id;
		Thread t = new Thread(() -> loadLyrics(fid, fn, fa, falbum, dur), "FireClient-Lyrics");
		t.setDaemon(true);
		t.start();
		if (!artUrl.isEmpty()) {
			final String url = artUrl;
			Thread a = new Thread(() -> loadArt(fid, url), "FireClient-SpotifyArt");
			a.setDaemon(true);
			a.start();
		}
	}

	private static void loadLyrics(String id, String name, String by, String album, long durMs) {
		Lyrics found = LyricsFetcher.fetch(name, by, album, durMs);
		if (id.equals(trackId)) {
			lyrics = found;
		}
	}

	private static void loadArt(String id, String url) {
		try {
			HttpResponse<byte[]> res = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(),
					HttpResponse.BodyHandlers.ofByteArray());
			if (res.statusCode() != 200) {
				return;
			}

			java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(res.body()));
			if (img == null) {
				return;
			}
			java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D g2 = scaled.createGraphics();
			g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(img, 0, 0, 64, 64, null);
			g2.dispose();
			ByteArrayOutputStream png = new ByteArrayOutputStream();
			javax.imageio.ImageIO.write(scaled, "png", png);
			byte[] bytes = png.toByteArray();
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> {
				try {
					if (!id.equals(trackId)) {
						return;
					}
					NativeImage image = NativeImage.read(bytes);
					Identifier tex = FireClientMod.id("spotify/art" + (artCounter++));
					mc.getTextureManager().register(tex, new DynamicTexture(() -> "fireclient spotify art", image));
					Identifier old = artId;
					artId = tex;
					art = tex;
					if (old != null) {
						mc.getTextureManager().release(old);
					}
				} catch (Exception e) {
					FireClientMod.LOGGER.warn("Spotify cover could not be loaded", e);
				}
			});
		} catch (Throwable e) {
		}
	}

	public static void openBrowser(String url) {
		Minecraft mc = Minecraft.getInstance();
		mc.keyboardHandler.setClipboard(url);
		try {
			String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
			String[] cmd = os.contains("win") ? new String[] {"rundll32", "url.dll,FileProtocolHandler", url}
					: os.contains("mac") ? new String[] {"open", url} : new String[] {"xdg-open", url};
			new ProcessBuilder(cmd).start();
		} catch (Throwable ignored) {
		}
	}

	private static String enc(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	private static String random(int n) {
		String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~";
		StringBuilder sb = new StringBuilder(n);
		for (int i = 0; i < n; i++) {
			sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
		}
		return sb.toString();
	}

	public static String mmss(long ms) {
		long s = Math.max(0, ms) / 1000L;
		return (s / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", s % 60);
	}
}
