package com.fireclient.mod.client.features;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.net.FireNet;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class WorldInvite {
	private static final String PREFIX = "fireclient://join/";
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();

	private WorldInvite() {
	}

	public static List<String> parse(String text) {
		if (text == null) {
			return null;
		}
		int i = text.indexOf(PREFIX);
		if (i < 0) {
			return null;
		}
		String rest = text.substring(i + PREFIX.length()).trim();
		int sp = rest.indexOf(' ');
		if (sp >= 0) {
			rest = rest.substring(0, sp);
		}
		List<String> out = new ArrayList<>();
		for (String part : rest.split("/")) {
			if (!part.isBlank()) {
				out.add(part);
			}
		}
		return out.isEmpty() ? null : out;
	}

	public static boolean inSingleplayerWorld() {
		return Minecraft.getInstance().level != null && integratedServer() != null;
	}

	private static Object integratedServer() {
		try {
			return Minecraft.getInstance().getSingleplayerServer();
		} catch (Throwable t) {
			return null;
		}
	}

	private static Method find(Object target, String name, int params) {
		for (Method m : target.getClass().getMethods()) {
			if (m.getName().equals(name) && m.getParameterCount() == params) {
				return m;
			}
		}
		return null;
	}

	private static int openToLan(Object server) {
		try {
			Method published = find(server, "isPublished", 0);
			boolean already = published != null && Boolean.TRUE.equals(published.invoke(server));
			if (!already) {
				int port = (int) Class.forName("net.minecraft.util.HttpUtil").getMethod("getAvailablePort").invoke(null);
				Method defaultMode = find(server, "getDefaultGameType", 0);
				Object mode = defaultMode != null ? defaultMode.invoke(server) : null;
				Method publish = find(server, "publishServer", 3);
				if (publish == null || mode == null) {
					return -1;
				}
				publish.invoke(server, mode, false, port);
			}
			Method getPort = find(server, "getPort", 0);
			if (getPort != null) {
				int port = (int) getPort.invoke(server);
				if (port > 0) {
					return port;
				}
			}
		} catch (Throwable t) {
			FireClientMod.LOGGER.warn("Could not open the world to LAN", t);
		}
		return -1;
	}

	private static String localIp() {
		try (DatagramSocket s = new DatagramSocket()) {
			s.connect(InetAddress.getByName("8.8.8.8"), 80);
			return s.getLocalAddress().getHostAddress();
		} catch (Exception e) {
			return null;
		}
	}

	private static String publicIp() {
		try {
			HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create("https://api.ipify.org")).timeout(Duration.ofSeconds(4)).GET().build(),
					HttpResponse.BodyHandlers.ofString());
			String ip = res.body() == null ? "" : res.body().trim();
			return res.statusCode() == 200 && ip.matches("[0-9a-fA-F:.]{7,45}") ? ip : null;
		} catch (Exception e) {
			return null;
		}
	}

	public static void invite(String friendUuid, FireNet.Done done) {
		Object server = integratedServer();
		if (server == null) {
			done.done(false, "Open a singleplayer world first");
			return;
		}
		int port = openToLan(server);
		if (port <= 0) {
			done.done(false, "Could not open the world to LAN");
			return;
		}
		final int lanPort = port;
		Thread t = new Thread(() -> {
			String pub = publicIp();
			String lan = localIp();
			StringBuilder link = new StringBuilder(PREFIX);
			if (pub != null) {
				link.append(pub).append(':').append(lanPort);
			}
			if (lan != null) {
				link.append(pub != null ? "/" : "").append(lan).append(':').append(lanPort);
			}
			if (pub == null && lan == null) {
				done.done(false, "Could not find your address");
				return;
			}
			FireNet.sendMessage(friendUuid, "Join my world! " + link, done);
		}, "FireClient-Invite");
		t.setDaemon(true);
		t.start();
	}
}
