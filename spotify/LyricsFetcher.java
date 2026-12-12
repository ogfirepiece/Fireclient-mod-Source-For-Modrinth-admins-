package com.fireclient.mod.client.spotify;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.regex.Pattern;

public final class LyricsFetcher {
	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	private static final Pattern SPEED = Pattern.compile("(?i)\\b(sped\\s*up|speed\\s*up|slowed(\\s*(down|\\+|and|&)?\\s*reverb)?|nightcore|daycore)\\b");
	private static final Pattern REMIX = Pattern.compile("(?i)\\b(remix|rmx|bootleg|mashup|flip|vip mix|live|acoustic|instrumental)\\b");
	private static final Pattern DASH_TAIL = Pattern.compile("\\s*[-\u2013]\\s.*$");
	private static final Pattern BRACKETS = Pattern.compile("\\s*[(\\[].*?[)\\]]");

	private LyricsFetcher() {
	}

	public static Lyrics fetch(String title, String artist, String album, long durMs) {
		try {
			String firstArtist = firstArtist(artist);
			String clean = clean(title);
			boolean sped = SPEED.matcher(title).find();

			if (!sped) {
				Lyrics l = get(title, firstArtist, album, durMs, durMs, false);
				if (l != null) {
					return l;
				}
				if (!clean.equals(title) && !clean.isBlank()) {
					l = get(clean, firstArtist, "", durMs, durMs, false);
					if (l != null) {
						return l;
					}
				}
			}

			String base = clean.isBlank() ? title : clean;
			String baseNoSpeed = SPEED.matcher(base).replaceAll("").replaceAll("\\s+", " ").trim();
			Lyrics best = search("track_name=" + enc(sped ? baseNoSpeed : base) + "&artist_name=" + enc(firstArtist), base, durMs, sped);
			if (best == null) {
				best = search("q=" + enc(firstArtist + " " + (sped ? baseNoSpeed : base)), base, durMs, sped);
			}
			return best == null ? Lyrics.EMPTY : best;
		} catch (Exception e) {
			return Lyrics.EMPTY;
		}
	}

	private static Lyrics get(String title, String artist, String album, long durMs, long fitMs, boolean stretch) throws IOException, InterruptedException {
		String url = "https://lrclib.net/api/get?artist_name=" + enc(artist) + "&track_name=" + enc(title)
				+ (album == null || album.isEmpty() ? "" : "&album_name=" + enc(album))
				+ (durMs > 0 ? "&duration=" + Math.round(durMs / 1000.0) : "");
		JsonElement root = request(url);
		if (root == null || !root.isJsonObject()) {
			return null;
		}
		return fromEntry(root.getAsJsonObject(), fitMs, stretch);
	}

	private static Lyrics search(String query, String wantTitle, long durMs, boolean sped) throws IOException, InterruptedException {
		JsonElement root = request("https://lrclib.net/api/search?" + query);
		if (root == null || !root.isJsonArray()) {
			return null;
		}
		JsonArray arr = root.getAsJsonArray();
		JsonObject best = null;
		double bestScore = -1;
		String want = norm(wantTitle);
		for (JsonElement e : arr) {
			if (!e.isJsonObject()) {
				continue;
			}
			JsonObject o = e.getAsJsonObject();
			if (syncedOf(o) == null) {
				continue;
			}
			double s = score(o, want, durMs, sped);
			if (s > bestScore) {
				bestScore = s;
				best = o;
			}
		}
		if (best == null || bestScore < 0.35) {
			return null;
		}
		return fromEntry(best, durMs, sped);
	}

	static double score(JsonObject o, String wantNorm, long durMs, boolean sped) {
		String name = str(o, "trackName");
		double s = 0;
		String n = norm(name);
		if (n.equals(wantNorm)) {
			s += 0.5;
		} else if (!wantNorm.isEmpty() && (n.contains(wantNorm) || wantNorm.contains(n))) {
			s += 0.25;
		} else {
			return -1;
		}
		boolean candRemix = REMIX.matcher(name).find();
		if (candRemix && !REMIX.matcher(wantNorm).find()) {
			s -= 0.3;
		}
		if (o.has("duration") && !o.get("duration").isJsonNull() && durMs > 0) {
			double diff = Math.abs(o.get("duration").getAsDouble() * 1000.0 - durMs);
			if (sped) {
				double ratio = o.get("duration").getAsDouble() * 1000.0 / durMs;
				s += ratio > 0.55 && ratio < 1.8 && Math.abs(ratio - 1.0) > 0.03 ? 0.3 : 0.1;
			} else if (diff <= 2000) {
				s += 0.5;
			} else if (diff <= 5000) {
				s += 0.3;
			} else if (diff <= 9000) {
				s += 0.1;
			} else {
				return -1;
			}
		} else {
			s += 0.1;
		}
		return s;
	}

	private static Lyrics fromEntry(JsonObject o, long durMs, boolean stretch) {
		String synced = syncedOf(o);
		if (synced == null) {
			return null;
		}
		double candMs = o.has("duration") && !o.get("duration").isJsonNull() ? o.get("duration").getAsDouble() * 1000.0 : 0;
		if (candMs > 0 && durMs > 0) {
			double diff = Math.abs(candMs - durMs);
			if (!stretch && diff > 6000) {
				return null;
			}
		}
		Lyrics l = Lyrics.parse(synced, durMs > 0 ? durMs : Math.round(candMs), "LRCLIB");
		if (l.isEmpty()) {
			return null;
		}
		if (stretch && candMs > 0 && durMs > 0 && Math.abs(candMs - durMs) > 2500) {
			l = l.scaled(durMs / candMs);
		}
		return l;
	}

	private static String syncedOf(JsonObject o) {
		if (o.has("instrumental") && !o.get("instrumental").isJsonNull() && o.get("instrumental").getAsBoolean()) {
			return null;
		}
		if (o.has("syncedLyrics") && !o.get("syncedLyrics").isJsonNull()) {
			String s = o.get("syncedLyrics").getAsString();
			return s.isBlank() ? null : s;
		}
		return null;
	}

	private static JsonElement request(String url) throws IOException, InterruptedException {
		HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
				.header("User-Agent", "FireClient (https://firenet.bonto.run)").GET().build(), HttpResponse.BodyHandlers.ofString());
		if (res.statusCode() != 200) {
			return null;
		}
		return GSON.fromJson(res.body(), JsonElement.class);
	}

	static String firstArtist(String artist) {
		String a = artist == null ? "" : artist;
		int c = a.indexOf(',');
		if (c > 0) {
			a = a.substring(0, c);
		}
		return a.trim();
	}

	static String clean(String title) {
		String t = BRACKETS.matcher(title).replaceAll("");
		t = DASH_TAIL.matcher(t).replaceAll("");
		return t.trim();
	}

	static String norm(String s) {
		String t = SPEED.matcher(clean(s == null ? "" : s)).replaceAll("");
		return t.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
	}

	private static String str(JsonObject o, String key) {
		return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
	}

	private static String enc(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	static boolean looksSped(String title) {
		return SPEED.matcher(title).find();
	}

}
