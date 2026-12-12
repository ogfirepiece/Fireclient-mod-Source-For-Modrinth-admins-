package com.fireclient.mod.client.features;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;


public final class DiscordRpc {

	public static volatile String status = "starting";

	private static final String DEFAULT_APP_ID = "1570422109434417152";
	private static final String LARGE_IMAGE = "fireclient";
	private static final long RESEND_MS = 15_000L;

	private record Frame(int op, JsonObject json) {
	}

	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "FireClient-DiscordIO");
		t.setDaemon(true);
		return t;
	});

	private static InputStream in;
	private static OutputStream out;
	private static AutoCloseableHolder holder;
	private static String connectedId = "";
	private static long started;
	private static boolean began;
	private static String lastDetails = "";
	private static long lastSent;
	private static boolean useButtons = true;
	private static String macTemp;
	private static boolean macTempTried;

	private interface AutoCloseableHolder {
		void close() throws IOException;
	}

	private DiscordRpc() {
	}

	public static synchronized void start() {
		if (began) {
			return;
		}
		began = true;
		started = System.currentTimeMillis() / 1000L;
		Thread t = new Thread(() -> {
			while (true) {
				try {
					tick();
				} catch (Throwable e) {
					setStatus("lost connection, retrying (" + e.getMessage() + ")");
					close();
				}
				try {
					Thread.sleep(5_000L);
				} catch (InterruptedException e) {
					return;
				}
			}
		}, "FireClient-DiscordRPC");
		t.setDaemon(true);
		t.start();
	}

	private static void setStatus(String s) {
		if (!s.equals(status)) {
			status = s;
			try {
				FireClientMod.LOGGER.info("Discord RPC: {}", s);
			} catch (Throwable ignored) {
			}
		}
	}

	private static String appId() {
		String configured = ModConfig.get().discordAppId;
		if (configured != null && configured.trim().matches("\\d{15,25}")) {
			return configured.trim();
		}
		return DEFAULT_APP_ID;
	}

	private static void tick() throws IOException {
		if (!Modules.flag("discordrpc", true)) {
			if (out != null) {
				close();
			}
			setStatus("off");
			return;
		}
		String id = appId();
		if (out == null || !id.equals(connectedId)) {
			close();
			if (!connect(id)) {
				return;
			}
		}
		Minecraft mc = Minecraft.getInstance();
		String details;
		if (mc.level == null) {
			details = "Idle";
		} else if (mc.getCurrentServer() != null) {
			details = "Playing " + mc.getCurrentServer().ip;
		} else {
			details = "Playing Singleplayer";
		}
		long now = System.currentTimeMillis();
		if (details.equals(lastDetails) && now - lastSent < RESEND_MS) {
			return;
		}
		if (!details.equals(lastDetails)) {
			started = now / 1000L;
		}

		JsonObject reply = setActivity(details, useButtons);
		if (isError(reply) && useButtons) {

			FireClientMod.LOGGER.warn("Discord RPC: activity with button refused ({}), retrying without the button", errorText(reply));
			useButtons = false;
			reply = setActivity(details, false);
		}
		if (isError(reply)) {
			lastDetails = "";
			setStatus("Discord refused the activity: " + errorText(reply));
			return;
		}
		lastDetails = details;
		lastSent = now;
		setStatus("connected" + (useButtons ? "" : " (without button)"));
	}

	private static JsonObject setActivity(String details, boolean withButton) throws IOException {
		JsonObject activity = new JsonObject();
		activity.addProperty("details", details);
		activity.addProperty("state", "FireClient");
		JsonObject ts = new JsonObject();
		ts.addProperty("start", started);
		activity.add("timestamps", ts);

		JsonObject assets = new JsonObject();
		assets.addProperty("large_image", LARGE_IMAGE);
		assets.addProperty("large_text", "FireClient");
		activity.add("assets", assets);

		if (withButton) {
			JsonObject button = new JsonObject();
			button.addProperty("label", "Download FireClient");
			button.addProperty("url", "https://fireclient.66ghz.com/?i=1");
			JsonArray buttons = new JsonArray();
			buttons.add(button);
			activity.add("buttons", buttons);
		}
		JsonObject args = new JsonObject();
		args.addProperty("pid", ProcessHandle.current().pid());
		args.add("activity", activity);
		JsonObject msg = new JsonObject();
		msg.addProperty("cmd", "SET_ACTIVITY");
		msg.add("args", args);
		String nonce = UUID.randomUUID().toString();
		msg.addProperty("nonce", nonce);
		write(1, msg.toString());
		return readReply(nonce);
	}

	private static boolean isError(JsonObject reply) {
		return reply != null && reply.has("evt") && !reply.get("evt").isJsonNull() && "ERROR".equals(reply.get("evt").getAsString());
	}

	private static String errorText(JsonObject reply) {
		try {
			JsonObject data = reply.getAsJsonObject("data");
			String code = data.has("code") ? data.get("code").getAsString() : "?";
			String message = data.has("message") ? data.get("message").getAsString() : "";
			return code + " " + message;
		} catch (Throwable t) {
			return String.valueOf(reply);
		}
	}



	private static boolean connect(String id) {
		try {
			boolean win = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
			if (win) {
				connectWindows();
			} else {
				connectUnix();
			}
			if (out == null) {
				setStatus("Discord is not running (no Discord socket found)");
				return false;
			}
			JsonObject hello = new JsonObject();
			hello.addProperty("v", 1);
			hello.addProperty("client_id", id);
			write(0, hello.toString());
			Frame f = readFrame();
			if (f.op() == 2) {
				throw new IOException("Discord closed the connection: " + errorText(wrapData(f.json())));
			}
			if (isError(f.json())) {
				throw new IOException("handshake refused: " + errorText(f.json()));
			}
			connectedId = id;
			setStatus("connected to Discord");
			return true;
		} catch (Throwable e) {
			setStatus("could not connect: " + e.getMessage());
			close();
			return false;
		}
	}

	private static JsonObject wrapData(JsonObject close) {
		JsonObject o = new JsonObject();
		o.add("data", close);
		return o;
	}

	private static void connectWindows() {
		for (int i = 0; i < 10 && out == null; i++) {
			try {
				final RandomAccessFile raf = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
				in = new InputStream() {
					@Override
					public int read() throws IOException {
						return raf.read();
					}

					@Override
					public int read(byte[] b, int o, int l) throws IOException {
						return raf.read(b, o, l);
					}
				};
				out = new OutputStream() {
					@Override
					public void write(int b) throws IOException {
						raf.write(b);
					}

					@Override
					public void write(byte[] b, int o, int l) throws IOException {
						raf.write(b, o, l);
					}
				};
				holder = raf::close;
			} catch (IOException ignored) {
				// no pipe with this number
			}
		}
	}

	private static void connectUnix() {
		List<Path> candidates = new ArrayList<>();
		for (String base : bases()) {
			for (String sub : new String[] {"", "/app/com.discordapp.Discord", "/snap.discord"}) {
				for (int i = 0; i < 10; i++) {
					candidates.add(Path.of(base + sub, "discord-ipc-" + i));
				}
			}
		}
		for (Path p : candidates) {
			if (!Files.exists(p)) {
				continue;
			}
			try {
				SocketChannel ch = SocketChannel.open(StandardProtocolFamily.UNIX);
				ch.connect(UnixDomainSocketAddress.of(p));
				in = Channels.newInputStream(ch);
				out = Channels.newOutputStream(ch);
				holder = ch::close;
				FireClientMod.LOGGER.info("Discord RPC: using socket {}", p);
				return;
			} catch (IOException ignored) {
				// stale socket file, try the next one
			}
		}
	}

	/** Folders where Discord puts its socket. macOS uses a per-user folder under /var/folders, not /tmp. */
	private static String[] bases() {
		Set<String> list = new LinkedHashSet<>();
		for (String k : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
			String v = System.getenv(k);
			if (v != null && !v.isEmpty()) {
				list.add(trimSlash(v));
			}
		}
		String tmp = System.getProperty("java.io.tmpdir");
		if (tmp != null && !tmp.isEmpty()) {
			list.add(trimSlash(tmp));
		}
		String mac = macTempDir();
		if (mac != null) {
			list.add(trimSlash(mac));
		}
		list.add("/tmp");
		return list.toArray(new String[0]);
	}

	private static String trimSlash(String s) {
		return s.length() > 1 && s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
	}

	private static String macTempDir() {
		if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac")) {
			return null;
		}
		if (!macTempTried) {
			macTempTried = true;
			try {
				Process p = new ProcessBuilder("getconf", "DARWIN_USER_TEMP_DIR").redirectErrorStream(true).start();
				String text = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
				if (p.waitFor(3, TimeUnit.SECONDS) && !text.isEmpty()) {
					macTemp = text;
				}
			} catch (Throwable ignored) {
				// fall back to the other folders
			}
		}
		return macTemp;
	}

	// ---- protocol ----

	private static void write(int op, String json) throws IOException {
		byte[] body = json.getBytes(StandardCharsets.UTF_8);
		ByteBuffer b = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
		b.putInt(op).putInt(body.length).put(body);
		out.write(b.array());
		out.flush();
	}

	/** Reads one frame, but never waits longer than 8 seconds for Discord. */
	private static Frame readFrame() throws IOException {
		final InputStream stream = in;
		if (stream == null) {
			throw new IOException("not connected");
		}
		CompletableFuture<Frame> future = CompletableFuture.supplyAsync(() -> {
			try {
				byte[] head = stream.readNBytes(8);
				if (head.length < 8) {
					throw new IOException("Discord closed the connection");
				}
				ByteBuffer hb = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
				int op = hb.getInt(0);
				int len = hb.getInt(4);
				if (len < 0 || len > 1 << 20) {
					throw new IOException("bad frame");
				}
				byte[] body = stream.readNBytes(len);
				JsonObject json = body.length == 0 ? new JsonObject()
						: JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
				return new Frame(op, json);
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		}, IO);
		try {
			return future.get(8, TimeUnit.SECONDS);
		} catch (TimeoutException e) {
			close();
			throw new IOException("Discord did not answer");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("interrupted");
		} catch (ExecutionException e) {
			Throwable c = e.getCause();
			throw c instanceof java.io.UncheckedIOException u ? u.getCause() : new IOException(String.valueOf(c));
		}
	}

	/** Reads frames until the answer to our request arrives (Discord may send other events in between). */
	private static JsonObject readReply(String nonce) throws IOException {
		for (int i = 0; i < 6; i++) {
			Frame f = readFrame();
			if (f.op() == 2) {
				throw new IOException("Discord closed the connection: " + errorText(wrapData(f.json())));
			}
			JsonObject j = f.json();
			if (j.has("nonce") && !j.get("nonce").isJsonNull() && nonce.equals(j.get("nonce").getAsString())) {
				return j;
			}
		}
		throw new IOException("no answer from Discord");
	}

	private static synchronized void close() {
		try {
			if (holder != null) {
				holder.close();
			}
		} catch (IOException ignored) {
			// already closed
		}
		holder = null;
		in = null;
		out = null;
		connectedId = "";
		lastDetails = "";
	}
}
