package com.fireclient.mod.client.features;

import com.fireclient.mod.client.module.Modules;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ScreenshotChat {
	public static final String PREFIX = "fcshot ";

	private ScreenshotChat() {
	}

	public static Component decorate(Component in) {
		try {
			if (in == null || !Modules.flag("screenshotchat", true)
					|| !(in.getContents() instanceof TranslatableContents tc) || !"screenshot.success".equals(tc.getKey())) {
				return in;
			}
			String name = null;
			for (Object a : tc.getArgs()) {
				String s = a instanceof Component c ? c.getString() : String.valueOf(a);
				if (s.toLowerCase().endsWith(".png")) {
					name = new File(s).getName();
				}
			}
			if (name == null || !valid(name)) {
				return in;
			}
			MutableComponent out = Component.literal("▣ ").withStyle(ChatFormatting.GOLD)
					.append(Component.literal("Screenshot ").withStyle(ChatFormatting.WHITE))
					.append(Component.literal(name).withStyle(ChatFormatting.GRAY))
					.append(Component.literal("  "))
					.append(button("[Copy]", ChatFormatting.GREEN, "copy", name, "Copy the image to the clipboard"))
					.append(Component.literal(" "))
					.append(button("[Delete]", ChatFormatting.RED, "delete", name, "Delete this screenshot"));
			return out;
		} catch (RuntimeException e) {
			return in;
		}
	}

	private static Component button(String label, ChatFormatting color, String action, String name, String tip) {
		Style st = Style.EMPTY.withColor(color).withBold(true)
				.withClickEvent(new ClickEvent.RunCommand(PREFIX + action + " " + name))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal(tip)));
		return Component.literal(label).withStyle(st);
	}

	private static boolean valid(String name) {
		return name.matches("[A-Za-z0-9_.\\- ]+\\.png") && !name.contains("..");
	}

	public static boolean handle(String command) {
		String c = command.startsWith("/") ? command.substring(1) : command;
		if (!c.startsWith(PREFIX)) {
			return false;
		}
		String[] p = c.substring(PREFIX.length()).split(" ", 2);
		if (p.length < 2 || !valid(p[1])) {
			return true;
		}
		Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots").resolve(p[1]);
		if (p[0].equals("delete")) {
			try {
				if (Files.deleteIfExists(file)) {
					Overlays.notice("Screenshot deleted");
				} else {
					Overlays.notice("Screenshot already gone");
				}
			} catch (Exception e) {
				Overlays.notice("Could not delete screenshot");
			}
		} else if (p[0].equals("copy")) {
			Thread t = new Thread(() -> {
				boolean ok = copy(file);
				Minecraft.getInstance().execute(() -> Overlays.notice(ok ? "Screenshot copied" : "Copy failed (clipboard tool missing)"));
			}, "FireClient-shot-copy");
			t.setDaemon(true);
			t.start();
		}
		return true;
	}

	private static boolean copy(Path file) {
		try {
			if (!Files.exists(file)) {
				return false;
			}
			String os = System.getProperty("os.name", "").toLowerCase();
			String f = file.toAbsolutePath().toString();
			ProcessBuilder pb;
			if (os.contains("win")) {
				String ps = "Add-Type -AssemblyName System.Windows.Forms; Add-Type -AssemblyName System.Drawing; "
						+ "$i=[System.Drawing.Image]::FromFile($env:FC_SHOT); [System.Windows.Forms.Clipboard]::SetImage($i); $i.Dispose()";
				pb = new ProcessBuilder("powershell", "-NoProfile", "-STA", "-Command", ps);
			} else if (os.contains("mac")) {
				pb = new ProcessBuilder("osascript", "-e", "set the clipboard to (read (POSIX file (system attribute \"FC_SHOT\")) as «class PNGf»)");
			} else if (System.getenv("WAYLAND_DISPLAY") != null) {
				pb = new ProcessBuilder("sh", "-c", "wl-copy --type image/png < \"$FC_SHOT\"");
			} else {
				pb = new ProcessBuilder("sh", "-c", "xclip -selection clipboard -t image/png -i \"$FC_SHOT\"");
			}
			pb.environment().put("FC_SHOT", f);
			pb.redirectErrorStream(true);
			Process pr = pb.start();
			pr.getInputStream().readAllBytes();
			return pr.waitFor() == 0;
		} catch (Exception e) {
			return false;
		}
	}
}
