package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.features.ChatFilter;
import com.fireclient.mod.client.features.WorldInvite;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.media.AviReader;
import com.fireclient.mod.client.media.MediaImages;
import com.fireclient.mod.client.media.MediaRef;
import com.fireclient.mod.client.phone.CallManager;
import com.fireclient.mod.client.phone.CameraApp;
import com.fireclient.mod.client.phone.MediaTextures;
import com.fireclient.mod.client.phone.VideoPlayer;
import com.fireclient.mod.client.phone.PhoneUi;
import com.fireclient.mod.client.phone.VideoFeed;
import com.fireclient.mod.client.phone.VoiceChat;
import com.fireclient.mod.client.ui.FireUi;
import com.fireclient.mod.client.ui.PartnerServers;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Friends screen, shaped like a phone: home screen with Messenger, Calls and Settings apps. */
public class FriendsScreen extends FireScreen {
	private enum Page {
		HOME, MSGS, CHAT, CALLS, SETTINGS, CAMERA, GALLERY, VIEWER, PICK
	}

	private record Bubble(List<String> lines, boolean mine, int w, int h, List<String> invite, String time, MediaRef media) {
	}

	private static final int STATUS = 12;
	private static final int HDR = 22;
	private static final int ROW = 28;
	private static final String[] APP_NAMES = {"Messenger", "Calls", "Camera", "Settings"};
	private static final String[] POS_NAMES = {"Top center", "Top left", "Top right", "Bottom center"};
	private static volatile String openChat;

	public static boolean isChatOpenWith(String uuid) {
		String c = openChat;
		return c != null && c.equals(uuid);
	}

	private final Screen parent;
	private EditBox addBox;
	private EditBox chatBox;
	private Page page = Page.HOME;
	private Page animPage = Page.HOME;
	private boolean animOpening;
	private long animStart;
	private float animCx;
	private float animCy;
	private String selected;
	private boolean callView;
	private boolean covered;
	private CallManager.State lastCallState = CallManager.State.IDLE;
	private long callViewAt;
	private int callsTab;
	private int msgTab;
	private int listScroll;
	private int maxListScroll;
	private int chatScroll;
	private int maxChatScroll;
	private final Map<String, Float> knobs = new HashMap<>();

	// phone geometry
	private int bx;
	private int by;
	private int bw;
	private int bh;
	private int sx;
	private int sy;
	private int sw;
	private int sh;

	public FriendsScreen(Screen parent) {
		super("Friends");
		this.parent = parent;
	}

	@Override
	protected long openAnimationMs() {
		return 260L;
	}

	@Override
	protected void init() {
		FireNet.start();
		FireNet.setChatOpen(true);
		bh = Math.min(this.height - 8, 270);
		bw = Math.max(118, Math.min(this.width - 10, (int) (bh * 0.56F)));
		bx = (this.width - bw) / 2;
		by = (this.height - bh) / 2;
		sx = bx + 5;
		sy = by + 8;
		sw = bw - 10;
		sh = bh - 8 - 22;

		addBox = new EditBox(this.font, sx + 4, sy + STATUS + HDR + 3, sw - 8 - 32, 16, Component.literal("Add friend"));
		addBox.setMaxLength(16);
		addBox.setHint(Component.literal("Add friend..."));
		this.addRenderableWidget(addBox);

		chatBox = new EditBox(this.font, sx + 4 + 20, sy + sh - 20, sw - 8 - 30 - 20, 16, Component.literal("Message"));
		chatBox.setMaxLength(300);
		chatBox.setHint(Component.literal("Message..."));
		this.addRenderableWidget(chatBox);
		addBox.setVisible(false);
		chatBox.setVisible(false);
	}

	@Override
	public void removed() {
		MediaTextures.releasePrefix("g:");
		MediaTextures.releasePrefix("c:");
		MediaTextures.release("view");
		MediaTextures.release("preview");
		if (!CallManager.inCall()) {
			VideoFeed.restoreCamera();
		}
		FireNet.setChatOpen(false);
		openChat = null;
		PhoneUi.suppressCard = false;
	}

	// ---- navigation ----

	private boolean frameAnim;

	private boolean animating() {
		return System.currentTimeMillis() - animStart < 240L && animStart != 0L;
	}

	private float animT() {
		return PhoneUi.ease((System.currentTimeMillis() - animStart) / 230.0F);
	}

	private void openApp(Page p, int icon) {
		int[] r = iconRect(icon);
		animCx = r[0] + r[2] / 2.0F;
		animCy = r[1] + r[2] / 2.0F;
		animPage = p;
		animOpening = true;
		animStart = System.currentTimeMillis();
		page = p;
		listScroll = 0;
		if (p == Page.CALLS) {
			CallManager.missedUnseen = 0;
		}
	}

	private void goHome() {
		if (page == Page.HOME) {
			return;
		}
		Page from = page == Page.CHAT ? Page.MSGS : page;
		int icon = from == Page.MSGS ? 0 : from == Page.CALLS ? 1 : from == Page.SETTINGS ? 3 : 2;
		int[] r = iconRect(icon);
		animCx = r[0] + r[2] / 2.0F;
		animCy = r[1] + r[2] / 2.0F;
		animPage = page;
		animOpening = false;
		animStart = System.currentTimeMillis();
		page = Page.HOME;
		openChat = null;
	}

	private void setPage(Page p) {
		page = p;
		listScroll = 0;
		chatScroll = 0;
	}

	private int[] iconRect(int i) {
		int size = sh < 190 ? 24 : 30;
		int colW = sw / 3;
		int x = sx + colW * (i % 3) + (colW - size) / 2;
		int y = sy + STATUS + (sh < 190 ? 38 : 52) + (i / 3) * (size + 22);
		return new int[] {x, y, size};
	}

	// ---- drawing ----

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		frameAnim = animating();
		for (int i = 5; i >= 1; i--) {
			FireUi.roundRect(g, bx - i, by - i + 4, bw + 2 * i, bh + 2 * i, 16 + i, 0x16000000);
		}
		FireUi.roundRect(g, bx, by, bw, bh, 16, 0xFF0A0B0E);
		FireUi.roundOutline(g, bx, by, bw, bh, 16, 0xFF3A3F4A);
		FireUi.roundRect(g, sx - 1, sy - 1, sw + 2, sh + 2, 8, 0xFF000000);
		if (page != Page.HOME && !frameAnim) {
			if (page == Page.CAMERA || page == Page.VIEWER) {
				FireUi.roundRect(g, sx, sy, sw, sh, 8, 0xFF000000);
			} else {
				appBackground(g, titleOf(page));
			}
		}
	}

	private static String titleOf(Page p) {
		return switch (p) {
			case MSGS -> "Messenger";
			case CALLS -> "Calls";
			case GALLERY -> "Gallery";
			case PICK -> "Send to";
			case SETTINGS -> "Settings";
			default -> "";
		};
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		if (CallManager.state != lastCallState) {
			if (CallManager.state == CallManager.State.ACTIVE || CallManager.state == CallManager.State.OUTGOING) {
				callView = true;
				callViewAt = System.currentTimeMillis();
			}
			if (CallManager.state == CallManager.State.IDLE) {
				callView = false;
			}
			lastCallState = CallManager.state;
		}
		boolean showCall = callView && CallManager.inCall();
		covered = showCall;
		PhoneUi.suppressCard = showCall;

		boolean anim = frameAnim;
		boolean showHome = page == Page.HOME || anim;
		if (showHome) {
			drawHome(g);
		}
		addBox.setVisible(false);
		chatBox.setVisible(false);
		if (page != Page.HOME || (anim && !animOpening)) {
			boolean pushed = false;
			if (anim) {
				float t = animT();
				float s = animOpening ? 0.2F + 0.8F * t : 1.0F - 0.8F * t;
				g.pose().pushMatrix();
				g.pose().translate(animCx * (1.0F - s), animCy * (1.0F - s));
				g.pose().scale(s, s);
				pushed = true;
			}
			drawApp(g, anim ? animPage : page, !anim && !showCall);
			if (pushed) {
				g.pose().popMatrix();
			}
		}
		drawStatusBar(g);
		drawHomeButton(g);
		if (showCall) {
			drawCallPage(g);
		}
	}

	private void drawStatusBar(GuiGraphicsExtractor g) {
		String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
		FireUi.textScaled(g, this.font, time, sx + 8, sy + 3, 0.85F, 0xFFFFFFFF, false);
		int right = sx + sw - 8;
		FireUi.roundRect(g, right - 14, sy + 3, 13, 6, 2, 0xFFFFFFFF);
		g.fill(right - 1, sy + 4, right, sy + 8, 0xFFB0B5BF);
		FireUi.roundRect(g, right - 13, sy + 4, 11, 4, 1, 0xFF34C759);
		int bars = FireNet.signedIn ? 4 : 1;
		for (int i = 0; i < 4; i++) {
			g.fill(right - 24 + i * 2, sy + 9 - (i + 1) * 2, right - 23 + i * 2 + 0, sy + 9, i < bars ? 0xFFFFFFFF : 0xFF555A63);
		}
		if (ModConfig.get().phoneDnd) {
			FireUi.textScaled(g, this.font, "DND", right - 44, sy + 4, 0.6F, 0xFFFFA14A, false);
		}
		FireUi.roundRect(g, sx + sw / 2 - 12, sy + 1, 24, 3, 1, 0xFF14161B);
	}

	private void drawHomeButton(GuiGraphicsExtractor g) {
		int cx = bx + bw / 2;
		int cy = by + bh - 11;
		boolean over = hover(cx - 9, cy - 9, 18, 18);
		float t = FireUi.hoverAnim(cx - 9, cy - 9, 18, 18, over);
		FireUi.roundRect(g, cx - 8, cy - 8, 16, 16, 8, 0xFF2A2E38);
		FireUi.roundOutline(g, cx - 8, cy - 8, 16, 16, 8, FireUi.lerp(0xFF4A4F5A, FireUi.ACCENT, t));
		FireUi.roundOutline(g, cx - 3, cy - 3, 7, 7, 2, FireUi.lerp(0xFF8A8F99, 0xFFFFFFFF, t));
		hit(cx - 9, cy - 9, 18, 18, () -> {
			if (callView) {
				callView = false;
			} else if (page == Page.HOME) {
				this.onClose();
			} else {
				goHome();
			}
		});
		if (over) {
			tip(page == Page.HOME && !callView ? "Close phone" : "Home");
		}
	}

	private void drawHome(GuiGraphicsExtractor g) {
		FireUi.roundGradient(g, sx, sy, sw, sh, 8, 0xFF1D1033, 0xFF4A1F0C);
		String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
		String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH));
		float scale = sh < 190 ? 1.8F : 2.4F;
		FireUi.textScaled(g, this.font, time, sx + (int) ((sw - this.font.width(time) * scale) / 2), sy + STATUS + 8, scale, 0xFFFFFFFF, true);
		FireUi.textScaled(g, this.font, date, sx + (int) ((sw - this.font.width(date) * 0.8F) / 2), sy + STATUS + 12 + (int) (9 * scale), 0.8F, 0xFFD0D4DC, false);

		int[] badge = {FireNet.UNREAD.values().stream().mapToInt(Integer::intValue).sum() + FireNet.incoming.size(), CallManager.missedUnseen, 0, 0};
		Page[] pages = {Page.MSGS, Page.CALLS, Page.CAMERA, Page.SETTINGS};
		for (int i = 0; i < 4; i++) {
			int[] r = iconRect(i);
			int x = r[0];
			int y = r[1];
			int size = r[2];
			boolean over = !frameAnim && hover(x, y, size, size);
			float t = FireUi.hoverAnim(x, y, size, size, over);
			int grow = (int) (t * 2);
			if (t > 0.05F) {
				FireUi.glow(g, x - grow, y - grow, size + grow * 2, size + grow * 2, size / 3, FireUi.ACCENT, t * 0.7F);
			}
			appIcon(g, i, x - grow, y - grow, size + grow * 2);
			String label = APP_NAMES[i];
			FireUi.textScaled(g, this.font, label, x + (int) ((size - this.font.width(label) * 0.75F) / 2), y + size + 4 + grow, 0.75F, 0xFFFFFFFF, true);
			if (badge[i] > 0) {
				String n = String.valueOf(Math.min(9, badge[i]));
				FireUi.roundRect(g, x + size - 6, y - 4, 11, 11, 5, PhoneUi.RED);
				g.text(this.font, n, x + size - 6 + (11 - this.font.width(n)) / 2, y - 2, 0xFFFFFFFF, false);
			}
			final int idx = i;
			if (!frameAnim && !covered) {
				hit(x, y, size, size + 12, () -> openApp(pages[idx], idx));
			}
		}
	}

	private void appIcon(GuiGraphicsExtractor g, int app, int x, int y, int size) {
		int cx = x + size / 2;
		int cy = y + size / 2;
		if (app == 0) {
			FireUi.roundGradient(g, x, y, size, size, size / 3, 0xFF4DA3FF, 0xFF7B4DFF);
			FireUi.roundRect(g, cx - 8, cy - 7, 16, 11, 4, 0xFFFFFFFF);
			g.fill(cx - 4, cy + 4, cx - 1, cy + 7, 0xFFFFFFFF);
			for (int i = 0; i < 3; i++) {
				g.fill(cx - 5 + i * 4, cy - 3, cx - 3 + i * 4, cy - 1, 0xFF6A5CFF);
			}
		} else if (app == 1) {
			FireUi.roundGradient(g, x, y, size, size, size / 3, 0xFF4FE07A, 0xFF1FA64A);
			PhoneUi.handsetUp(g, cx, cy, 2, 0xFFFFFFFF);
		} else if (app == 2) {
			FireUi.roundGradient(g, x, y, size, size, size / 3, 0xFF3A3F4A, 0xFF14161B);
			FireUi.roundRect(g, cx - 9, cy - 5, 18, 12, 3, 0xFFFFFFFF);
			g.fill(cx - 4, cy - 8, cx + 2, cy - 5, 0xFFFFFFFF);
			FireUi.roundRect(g, cx - 4, cy - 3, 8, 8, 4, 0xFF222733);
			FireUi.roundRect(g, cx - 2, cy - 1, 4, 4, 2, 0xFF4DA3FF);
		} else {
			FireUi.roundGradient(g, x, y, size, size, size / 3, 0xFF9AA0AB, 0xFF5C6270);
			FireUi.roundOutline(g, cx - 6, cy - 6, 12, 12, 6, 0xFFFFFFFF);
			FireUi.roundOutline(g, cx - 5, cy - 5, 10, 10, 5, 0xFFFFFFFF);
			FireUi.roundRect(g, cx - 2, cy - 2, 4, 4, 2, 0xFFFFFFFF);
			g.fill(cx - 1, cy - 9, cx + 1, cy - 6, 0xFFFFFFFF);
			g.fill(cx - 1, cy + 6, cx + 1, cy + 9, 0xFFFFFFFF);
			g.fill(cx - 9, cy - 1, cx - 6, cy + 1, 0xFFFFFFFF);
			g.fill(cx + 6, cy - 1, cx + 9, cy + 1, 0xFFFFFFFF);
		}
	}

	private void appBackground(GuiGraphicsExtractor g, String title) {
		FireUi.roundRect(g, sx, sy, sw, sh, 8, 0xFF0F1116);
		g.fill(sx, sy + STATUS + HDR - 1, sx + sw, sy + STATUS + HDR, 0xFF22262F);
		g.text(this.font, title, sx + 8, sy + STATUS + 7, FireUi.TEXT, true);
	}

	private void drawApp(GuiGraphicsExtractor g, Page p, boolean interactive) {
		switch (p) {
			case MSGS -> drawMessages(g, interactive);
			case CHAT -> drawChat(g, interactive);
			case CALLS -> drawCalls(g, interactive);
			case SETTINGS -> drawSettings(g, interactive);
			case CAMERA -> drawCamera(g, interactive);
			case GALLERY -> drawGallery(g, interactive);
			case VIEWER -> drawViewer(g, interactive);
			case PICK -> drawPick(g, interactive);
			default -> {
			}
		}
	}

	private List<FireNet.Profile> sortedFriends() {
		List<FireNet.Profile> f = new ArrayList<>(FireNet.friends);
		f.sort((a, b) -> a.online() != b.online() ? (a.online() ? -1 : 1) : a.name().compareToIgnoreCase(b.name()));
		return f;
	}

	private FireNet.Profile friend(String uuid) {
		for (FireNet.Profile f : FireNet.friends) {
			if (f.uuid().equals(uuid)) {
				return f;
			}
		}
		return null;
	}

	private void dot(GuiGraphicsExtractor g, int x, int y, int size, boolean online) {
		int d = Math.max(6, size / 3);
		FireUi.roundRect(g, x + size - d + 1, y + size - d + 1, d, d, d / 2, 0xFF0F1116);
		FireUi.roundRect(g, x + size - d + 2, y + size - d + 2, d - 2, d - 2, (d - 2) / 2, online ? 0xFF3DDC4A : 0xFF555A63);
	}

	private void scrollbar(GuiGraphicsExtractor g, int areaX, int areaY, int areaW, int areaH, int scroll, int max) {
		if (max > 0) {
			int thumbH = Math.max(14, areaH * areaH / (areaH + max));
			int thumbY = areaY + (areaH - thumbH) * scroll / max;
			FireUi.roundRect(g, areaX + areaW - 3, thumbY, 2, thumbH, 1, 0x60FFFFFF);
		}
	}

	private void callPill(GuiGraphicsExtractor g, int x, int y, boolean video, boolean enabled, boolean active, Runnable action) {
		int w = 20;
		int h = 14;
		boolean over = active && enabled && hover(x, y, w, h);
		float t = FireUi.hoverAnim(x, y, w, h, over);
		int base = enabled ? (video ? 0xFF2F6FE0 : 0xFF1FA64A) : 0xFF2A2E38;
		FireUi.roundRect(g, x, y, w, h, 5, FireUi.lerp(base, 0xFFFFFFFF, t * 0.2F));
		int ink = enabled ? 0xFFFFFFFF : 0xFF6A6F79;
		if (video) {
			PhoneUi.camera(g, x + w / 2, y + h / 2, ink);
		} else {
			PhoneUi.handsetUp(g, x + w / 2, y + h / 2, 1, ink);
		}
		if (active) {
			hit(x, y, w, h, () -> {
				if (!enabled) {
					showToast("Friend is offline");
				} else {
					action.run();
				}
			});
		}
		if (over) {
			tip(video ? "Video call" : "Call");
		}
	}

	private void startCall(FireNet.Profile p, boolean video) {
		if (!FireNet.signedIn) {
			showToast("FireNet: " + FireNet.status);
			return;
		}
		if (CallManager.state != CallManager.State.IDLE) {
			showToast("Already in a call");
			return;
		}
		CallManager.call(p, video);
	}

	// ---- Messenger ----

	private void drawMessages(GuiGraphicsExtractor g, boolean interactive) {
		if (frameAnim) {
			appBackground(g, "Messenger");
		}
		int top = sy + STATUS + HDR;
		addBox.setVisible(interactive);
		addBox.setEditable(interactive);
		if (interactive) {
			btn(g, sx + sw - 4 - 28, top + 3, 28, 16, "Add", true, this::addFriend);
		}
		List<FireNet.Profile> in = new ArrayList<>(FireNet.incoming);
		List<FireNet.Profile> out = new ArrayList<>(FireNet.outgoing);

		// tabs: Chats | Requests (n)
		int ty = top + 22;
		int tw = sw / 2;
		String[] tabs = {"Chats", in.isEmpty() ? "Requests" : "Requests (" + in.size() + ")"};
		for (int i = 0; i < 2; i++) {
			int tx = sx + i * tw;
			boolean sel = msgTab == i;
			boolean over = interactive && hover(tx, ty, tw, 16);
			int color = sel ? FireUi.TEXT : (over ? 0xFFD0D4DC : 0xFF8A8F99);
			if (i == 1 && !in.isEmpty() && !sel) {
				color = FireUi.ACCENT_SOFT;
			}
			g.text(this.font, tabs[i], tx + (tw - this.font.width(tabs[i])) / 2, ty + 4, color, false);
			if (sel) {
				g.fill(tx + 8, ty + 15, tx + tw - 8, ty + 16, FireUi.ACCENT);
			}
			final int idx = i;
			if (interactive) {
				hit(tx, ty, tw, 16, () -> {
					msgTab = idx;
					listScroll = 0;
				});
			}
		}
		int areaX = sx + 2;
		int areaY = ty + 19;
		int areaW = sw - 4;
		int areaH = sy + sh - 4 - areaY;
		if (msgTab == 0) {
			drawChatList(g, areaX, areaY, areaW, areaH, interactive);
		} else {
			drawRequests(g, in, out, areaX, areaY, areaW, areaH, interactive);
		}
	}

	private void drawChatList(GuiGraphicsExtractor g, int areaX, int areaY, int areaW, int areaH, boolean interactive) {
		List<FireNet.Profile> friends = sortedFriends();
		maxListScroll = Math.max(0, friends.size() * (ROW + 2) - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		if (friends.isEmpty()) {
			String msg = FireNet.signedIn ? "No friends yet. Type a name above and press Add." : "FireNet: " + FireNet.status;
			FireUi.textScaled(g, this.font, fit(msg, (int) ((areaW - 8) / 0.8F)), areaX + 6, areaY + 8, 0.8F, 0xFF8A8F99, false);
			return;
		}
		g.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		int y = areaY - listScroll;
		for (FireNet.Profile p : friends) {
			if (y + ROW > areaY && y < areaY + areaH) {
				boolean act = interactive && y >= areaY - 2 && y + ROW <= areaY + areaH + 2;
				boolean over = act && hover(areaX, y, areaW - 4, ROW);
				float t = FireUi.hoverAnim(areaX, y, areaW - 4, ROW, over);
				FireUi.roundRect(g, areaX, y, areaW - 4, ROW, 8, FireUi.lerp(0xFF161920, 0xFF1F232C, t));
				PhoneUi.avatar(g, this.font, areaX + 4, y + 4, 20, p.name());
				dot(g, areaX + 4, y + 4, 20, p.online());
				int unread = FireNet.UNREAD.getOrDefault(p.uuid(), 0);
				g.text(this.font, fit(p.name(), areaW - 56), areaX + 29, y + 5, p.online() ? FireUi.TEXT : 0xFF8A8F99, false);
				List<FireNet.Msg> convo = FireNet.CONVOS.get(p.uuid());
				String last = "";
				if (convo != null && !convo.isEmpty()) {
					FireNet.Msg m = convo.get(convo.size() - 1);
					MediaRef mr = MediaRef.parse(m.text());
					last = mr != null ? mr.label() : WorldInvite.parse(m.text()) != null ? "World invite" : ChatFilter.isBlocked(m.text()) ? "(hidden)" : m.text();
				}
				FireUi.textScaled(g, this.font, fit(last.isEmpty() ? (p.online() ? "Online" : "Offline") : last, (int) ((areaW - 56) / 0.7F)), areaX + 29, y + 16, 0.7F, unread > 0 ? 0xFFFFFFFF : 0xFF6A6F79, false);
				if (unread > 0) {
					FireUi.roundRect(g, areaX + areaW - 24, y + 8, 14, 12, 6, FireUi.ACCENT);
					String n = String.valueOf(Math.min(unread, 9));
					g.text(this.font, n, areaX + areaW - 17 - this.font.width(n) / 2, y + 10, FireUi.TEXT, false);
				}
				if (act) {
					hit(areaX, y, areaW - 4, ROW, () -> openChatWith(p));
				}
			}
			y += ROW + 2;
		}
		g.disableScissor();
		scrollbar(g, areaX, areaY, areaW, areaH, listScroll, maxListScroll);
	}

	private void drawRequests(GuiGraphicsExtractor g, List<FireNet.Profile> in, List<FireNet.Profile> out, int areaX, int areaY, int areaW, int areaH, boolean interactive) {
		int rows = in.size() + out.size();
		int heads = (in.isEmpty() ? 0 : 1) + (out.isEmpty() ? 0 : 1);
		int total = rows * (ROW + 2) + heads * 12;
		maxListScroll = Math.max(0, total - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		if (rows == 0) {
			FireUi.textScaled(g, this.font, "No friend requests.", areaX + 6, areaY + 8, 0.8F, 0xFF8A8F99, false);
			FireUi.textScaled(g, this.font, "Requests you get or send show up here.", areaX + 6, areaY + 20, 0.7F, 0xFF6A6F79, false);
			return;
		}
		g.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		int y = areaY - listScroll;
		if (!in.isEmpty()) {
			FireUi.textScaled(g, this.font, "RECEIVED - " + in.size(), areaX + 6, y + 3, 0.7F, 0xFF8A8F99, false);
			y += 12;
		}
		for (FireNet.Profile p : in) {
			if (y + ROW > areaY && y < areaY + areaH) {
				boolean act = interactive && y >= areaY - 2 && y + ROW <= areaY + areaH + 2;
				FireUi.roundRect(g, areaX, y, areaW - 4, ROW, 8, 0xFF241A0E);
				PhoneUi.avatar(g, this.font, areaX + 4, y + 4, 20, p.name());
				g.text(this.font, fit(p.name(), areaW - 90), areaX + 29, y + 5, FireUi.TEXT, false);
				FireUi.textScaled(g, this.font, "wants to be friends", areaX + 29, y + 16, 0.7F, 0xFF8A8F99, false);
				if (act) {
					btn(g, areaX + areaW - 4 - 56, y + 6, 26, 16, "Yes", true, () -> FireNet.friendAction("accept", p.uuid(), null));
					btn(g, areaX + areaW - 4 - 28, y + 6, 26, 16, "No", false, () -> FireNet.friendAction("decline", p.uuid(), null));
				}
			}
			y += ROW + 2;
		}
		if (!out.isEmpty()) {
			FireUi.textScaled(g, this.font, "SENT - " + out.size(), areaX + 6, y + 3, 0.7F, 0xFF8A8F99, false);
			y += 12;
		}
		for (FireNet.Profile p : out) {
			if (y + ROW > areaY && y < areaY + areaH) {
				boolean act = interactive && y >= areaY - 2 && y + ROW <= areaY + areaH + 2;
				FireUi.roundRect(g, areaX, y, areaW - 4, ROW, 8, 0xFF161920);
				PhoneUi.avatar(g, this.font, areaX + 4, y + 4, 20, p.name());
				g.text(this.font, fit(p.name(), areaW - 70), areaX + 29, y + 5, FireUi.TEXT, false);
				FireUi.textScaled(g, this.font, "pending", areaX + 29, y + 16, 0.7F, 0xFF6A6F79, false);
				if (act) {
					btn(g, areaX + areaW - 4 - 40, y + 6, 38, 16, "Cancel", false, () -> FireNet.friendAction("decline", p.uuid(), null));
				}
			}
			y += ROW + 2;
		}
		g.disableScissor();
		scrollbar(g, areaX, areaY, areaW, areaH, listScroll, maxListScroll);
	}

	private void openChatWith(FireNet.Profile p) {
		selected = p.uuid();
		openChat = p.uuid();
		FireNet.UNREAD.remove(p.uuid());
		setPage(Page.CHAT);
	}

	private void drawChat(GuiGraphicsExtractor g, boolean interactive) {
		FireNet.Profile who = friend(selected);
		if (who == null) {
			if (page == Page.CHAT) {
				setPage(Page.MSGS);
				openChat = null;
			}
			return;
		}
		if (page == Page.CHAT) {
			openChat = who.uuid();
			FireNet.UNREAD.remove(who.uuid());
		}
		if (frameAnim) {
			appBackground(g, "");
		}
		int top = sy + STATUS;
		boolean live = interactive;
		// header
		if (live) {
			btn(g, sx + 3, top + 4, 14, 14, "<", false, () -> {
				setPage(Page.MSGS);
				selected = null;
				openChat = null;
			});
		}
		PhoneUi.avatar(g, this.font, sx + 20, top + 3, 16, who.name());
		dot(g, sx + 20, top + 3, 16, who.online());
		g.text(this.font, fit(who.name(), sw - 90), sx + 39, top + 7, FireUi.TEXT, true);
		boolean canCall = who.online();
		callPill(g, sx + sw - 4 - 20, top + 4, true, canCall, live, () -> startCall(who, true));
		callPill(g, sx + sw - 4 - 44, top + 4, false, canCall, live, () -> startCall(who, false));

		// quick actions row
		int rowY = top + HDR + 1;
		int ax = sx + 4;
		if (live) {
			btn(g, ax, rowY, 38, 12, "Invite", false, () -> invite(who));
			ax += 41;
			boolean joinable = who.online() && who.server() != null && !who.server().isBlank() && !"Singleplayer".equalsIgnoreCase(who.server());
			if (joinable) {
				btn(g, ax, rowY, 34, 12, "Join", true, () -> joinAddress(who.name(), who.server()));
				ax += 37;
			}
			btn(g, sx + sw - 4 - 44, rowY, 44, 12, "Remove", false, () -> {
				FireNet.friendAction("remove", who.uuid(), null);
				setPage(Page.MSGS);
				selected = null;
				openChat = null;
			});
		}

		int cx = sx + 4;
		int cw = sw - 8;
		int areaY = rowY + 16;
		int areaH = sy + sh - 24 - areaY;
		String me = FireNet.myUuid();
		SimpleDateFormat fmt = new SimpleDateFormat("HH:mm");
		List<FireNet.Msg> all = new ArrayList<>(FireNet.CONVOS.getOrDefault(who.uuid(), List.of()));
		List<FireNet.Msg> msgs = all.subList(Math.max(0, all.size() - 60), all.size());
		int maxTextW = Math.max(40, (int) (cw * 0.78F) - 12);
		List<Bubble> bubbles = new ArrayList<>();
		int total = 0;
		for (FireNet.Msg m : msgs) {
			boolean mine = m.from().equals(me);
			List<String> inv = WorldInvite.parse(m.text());
			String time = fmt.format(new Date(m.at()));
			Bubble b;
			MediaRef media = MediaRef.parse(m.text());
			if (media != null) {
				b = new Bubble(List.of(), mine, 56, 96, null, time, media);
			} else if (inv != null) {
				b = new Bubble(List.of(), mine, Math.min(cw - 4, 150), mine ? 40 : 56, inv, time, null);
			} else {
				List<String> lines = new ArrayList<>();
				int widest = 0;
				String shown = !mine && ChatFilter.isBlocked(m.text()) ? "(message hidden by the chat filter)" : m.text();
				for (var seq : this.font.split(Component.literal(shown), maxTextW)) {
					StringBuilder sb = new StringBuilder();
					seq.accept((i, style, cp) -> {
						sb.appendCodePoint(cp);
						return true;
					});
					lines.add(sb.toString());
					widest = Math.max(widest, this.font.width(sb.toString()));
				}
				widest = Math.max(widest, 30);
				b = new Bubble(lines, mine, widest + 12, lines.size() * 10 + 8 + 8, null, time, null);
			}
			bubbles.add(b);
			total += b.h() + 4;
		}
		maxChatScroll = Math.max(0, total - areaH);
		chatScroll = Math.max(0, Math.min(maxChatScroll, chatScroll));
		g.enableScissor(cx - 2, areaY, cx + cw + 2, areaY + areaH);
		int y = areaY + areaH + chatScroll;
		for (int i = bubbles.size() - 1; i >= 0; i--) {
			Bubble b = bubbles.get(i);
			y -= b.h();
			if (y + b.h() < areaY) {
				break;
			}
			if (y < areaY + areaH) {
				boolean full = y >= areaY && y + b.h() <= areaY + areaH;
				drawBubble(g, b, b.mine() ? cx + cw - b.w() : cx, y, who, full && live);
			}
			y -= 4;
		}
		g.disableScissor();
		if (bubbles.isEmpty()) {
			FireUi.textScaled(g, this.font, "No messages yet. Say hi!", cx + 2, areaY + 6, 0.8F, 0xFF6A6F79, false);
		}
		chatBox.setVisible(live);
		chatBox.setEditable(live);
		if (live) {
			btn(g, sx + sw - 4 - 26, sy + sh - 20, 26, 16, ">", true, this::send);
			btn(g, sx + 4, sy + sh - 20, 18, 16, "+", false, () -> openGallery(who.uuid()));
			if (hover(sx + 4, sy + sh - 20, 18, 16)) {
				tip("Send a photo or video");
			}
		}
	}

	private void drawBubble(GuiGraphicsExtractor g, Bubble b, int x, int y, FireNet.Profile who, boolean active) {
		if (b.media() != null) {
			MediaRef ref = b.media();
			FireUi.roundRect(g, x, y, b.w(), b.h(), 8, b.mine() ? 0xFFB8400F : 0xFF1C212B);
			int tw = b.w() - 6;
			int th = b.h() - 17;
			MediaTextures.Tex t = MediaTextures.request("c:" + ref.id(), () -> remoteThumbPng(ref));
			if (t != null) {
				MediaTextures.draw(g, t, x + 3, y + 3, tw, th);
			} else {
				FireUi.roundRect(g, x + 3, y + 3, tw, th, 5, 0xFF222733);
				String w = MediaTextures.failed("c:" + ref.id()) ? "gone" : "...";
				FireUi.textScaled(g, this.font, w, x + 3 + (tw - (int) (this.font.width(w) * 0.8F)) / 2, y + 3 + th / 2 - 3, 0.8F, 0xFF8A8F99, false);
			}
			if (ref.video()) {
				int pcx = x + 3 + tw / 2;
				int pcy = y + 3 + th / 2;
				FireUi.roundRect(g, pcx - 8, pcy - 8, 16, 16, 8, 0xAA000000);
				g.fill(pcx - 2, pcy - 4, pcx - 1, pcy + 4, 0xFFFFFFFF);
				g.fill(pcx - 1, pcy - 3, pcx, pcy + 3, 0xFFFFFFFF);
				g.fill(pcx, pcy - 2, pcx + 1, pcy + 2, 0xFFFFFFFF);
				g.fill(pcx + 1, pcy - 1, pcx + 2, pcy + 1, 0xFFFFFFFF);
			}
			FireUi.textScaled(g, this.font, ref.label(), x + 5, y + b.h() - 11, 0.7F, 0xFFFFFFFF, false);
			if (active) {
				hit(x, y, b.w(), b.h(), () -> openViewerRemote(ref));
			}
			return;
		}
		if (b.invite() != null) {
			FireUi.roundGradient(g, x, y, b.w(), b.h(), 8, 0xFF3A200E, 0xFF241408);
			FireUi.roundOutline(g, x, y, b.w(), b.h(), 8, FireUi.ACCENT);
			FireUi.textScaled(g, this.font, "WORLD INVITE", x + 6, y + 5, 0.7F, FireUi.ACCENT_SOFT, false);
			String line = b.mine() ? "You invited " + who.name() : who.name() + " invited you";
			g.text(this.font, fit(line, b.w() - 12), x + 6, y + 15, FireUi.TEXT, false);
			if (b.mine()) {
				FireUi.textScaled(g, this.font, "World is open to LAN.", x + 6, y + 28, 0.7F, 0xFF8A8F99, false);
			} else if (active) {
				int bxx = x + 6;
				List<String> addrs = b.invite();
				for (int i = 0; i < addrs.size() && i < 2; i++) {
					String addr = addrs.get(i);
					String label = addrs.size() == 1 ? "Join" : i == 0 ? "Internet" : "LAN";
					int w = this.font.width(label) + 12;
					btn(g, bxx, y + 38, w, 14, label, i == 0, () -> joinAddress(who.name(), addr));
					bxx += w + 3;
				}
			}
			return;
		}
		if (b.mine()) {
			FireUi.roundGradient(g, x, y, b.w(), b.h(), 8, 0xFFE8541A, 0xFFB8400F);
		} else {
			FireUi.roundRect(g, x, y, b.w(), b.h(), 8, 0xFF1C212B);
		}
		int ty = y + 4;
		for (String line : b.lines()) {
			g.text(this.font, line, x + 6, ty, FireUi.TEXT, false);
			ty += 10;
		}
		FireUi.textScaled(g, this.font, b.time(), x + b.w() - 6 - (int) (this.font.width(b.time()) * 0.65F), y + b.h() - 8, 0.65F, b.mine() ? 0xFFFFD2B8 : 0xFF6A6F79, false);
	}

	private static final long SEND_COOLDOWN_MS = 1200L;
	private long lastSend;

	private void send() {
		String text = chatBox.getValue().trim();
		if (selected == null || text.isEmpty()) {
			return;
		}
		if (ChatFilter.isBlocked(text)) {
			showToast("Message blocked by the chat filter");
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastSend < SEND_COOLDOWN_MS) {
			showToast("Slow down, one message every 1.2 seconds");
			return;
		}
		lastSend = now;
		chatBox.setValue("");
		chatScroll = 0;
		FireNet.sendMessage(selected, text, (ok, msg) -> {
			if (!ok) {
				this.minecraft.execute(() -> showToast(msg));
			}
		});
	}

	private void addFriend() {
		String name = addBox.getValue().trim();
		if (name.isEmpty()) {
			return;
		}
		addBox.setValue("");
		FireNet.sendRequest(name, (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Request sent to " + name : msg)));
	}

	private void invite(FireNet.Profile who) {
		if (!who.online()) {
			showToast(who.name() + " is offline");
			return;
		}
		if (!WorldInvite.inSingleplayerWorld()) {
			showToast("Open a singleplayer world first");
			return;
		}
		WorldInvite.invite(who.uuid(), (ok, msg) -> this.minecraft.execute(() ->
				showToast(ok ? "Invite sent to " + who.name() : msg)));
	}

	private void joinAddress(String name, String address) {
		if (!PartnerServers.join(this, new PartnerServers.Partner(name, address, ""))) {
			this.minecraft.keyboardHandler.setClipboard(address);
			showToast("Could not join automatically. Address copied.");
		}
	}

	// ---- Calls ----

	private static String ago(long at) {
		long s = Math.max(0, (System.currentTimeMillis() - at) / 1000L);
		if (s < 60) {
			return "now";
		}
		if (s < 3600) {
			return s / 60 + "m ago";
		}
		if (s < 86400) {
			return s / 3600 + "h ago";
		}
		return s / 86400 + "d ago";
	}

	private void drawCalls(GuiGraphicsExtractor g, boolean interactive) {
		if (frameAnim) {
			appBackground(g, "Calls");
		}
		CallManager.missedUnseen = 0;
		int top = sy + STATUS;
		if (interactive && callsTab == 0 && !CallManager.history().isEmpty()) {
			btn(g, sx + sw - 4 - 34, top + 4, 34, 14, "Clear", false, CallManager::clearHistory);
		}
		// tabs
		int ty = top + HDR;
		String[] tabs = {"Recents", "Friends"};
		int tw = sw / 2;
		for (int i = 0; i < 2; i++) {
			int tx = sx + i * tw;
			boolean sel = callsTab == i;
			boolean over = interactive && hover(tx, ty, tw, 16);
			g.text(this.font, tabs[i], tx + (tw - this.font.width(tabs[i])) / 2, ty + 4, sel ? FireUi.TEXT : (over ? 0xFFD0D4DC : 0xFF8A8F99), false);
			if (sel) {
				g.fill(tx + 8, ty + 15, tx + tw - 8, ty + 16, FireUi.ACCENT);
			}
			final int idx = i;
			if (interactive) {
				hit(tx, ty, tw, 16, () -> {
					callsTab = idx;
					listScroll = 0;
				});
			}
		}
		int areaX = sx + 2;
		int areaY = ty + 20;
		int areaW = sw - 4;
		int areaH = sy + sh - 4 - areaY;
		if (callsTab == 0) {
			drawRecents(g, areaX, areaY, areaW, areaH, interactive);
		} else {
			drawCallFriends(g, areaX, areaY, areaW, areaH, interactive);
		}
	}

	private void drawRecents(GuiGraphicsExtractor g, int areaX, int areaY, int areaW, int areaH, boolean interactive) {
		List<CallManager.Entry> list = CallManager.history();
		maxListScroll = Math.max(0, list.size() * (ROW + 2) - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		if (list.isEmpty()) {
			FireUi.textScaled(g, this.font, "No calls yet.", areaX + 6, areaY + 8, 0.8F, 0xFF8A8F99, false);
			return;
		}
		g.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		int y = areaY - listScroll;
		for (CallManager.Entry e : list) {
			if (y + ROW > areaY && y < areaY + areaH) {
				boolean act = interactive && y >= areaY - 2 && y + ROW <= areaY + areaH + 2;
				boolean missed = e.status().equals("missed") || e.status().equals("noanswer") || e.status().equals("declined") || e.status().equals("busy") || e.status().equals("cancelled");
				FireUi.roundRect(g, areaX, y, areaW - 4, ROW, 8, 0xFF161920);
				PhoneUi.avatar(g, this.font, areaX + 4, y + 4, 20, e.name());
				g.text(this.font, fit(e.name(), areaW - 80), areaX + 29, y + 5, e.status().equals("missed") ? PhoneUi.RED : FireUi.TEXT, false);
				String status = switch (e.status()) {
					case "answered" -> PhoneUi.duration(e.seconds());
					case "noanswer" -> "No answer";
					case "cancelled" -> "Cancelled";
					case "declined" -> e.outgoing() ? "Declined" : "You declined";
					case "busy" -> "Busy";
					default -> "Missed";
				};
				String sub = (e.outgoing() ? "Outgoing" : "Incoming") + (e.video() ? " video" : "") + " - " + status + " - " + ago(e.at());
				FireUi.textScaled(g, this.font, fit(sub, (int) ((areaW - 80) / 0.7F)), areaX + 29, y + 16, 0.7F, missed && !e.outgoing() ? 0xFFFF7B72 : 0xFF6A6F79, false);
				FireNet.Profile f = friend(e.uuid());
				if (f != null) {
					callPill(g, areaX + areaW - 4 - 22, y + 7, true, f.online(), act, () -> startCall(f, true));
					callPill(g, areaX + areaW - 4 - 44, y + 7, false, f.online(), act, () -> startCall(f, false));
				}
			}
			y += ROW + 2;
		}
		g.disableScissor();
		scrollbar(g, areaX, areaY, areaW, areaH, listScroll, maxListScroll);
	}

	private void drawCallFriends(GuiGraphicsExtractor g, int areaX, int areaY, int areaW, int areaH, boolean interactive) {
		List<FireNet.Profile> friends = sortedFriends();
		maxListScroll = Math.max(0, friends.size() * (ROW + 2) - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		if (friends.isEmpty()) {
			FireUi.textScaled(g, this.font, "Add friends in Messenger.", areaX + 6, areaY + 8, 0.8F, 0xFF8A8F99, false);
			return;
		}
		g.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		int y = areaY - listScroll;
		for (FireNet.Profile p : friends) {
			if (y + ROW > areaY && y < areaY + areaH) {
				boolean act = interactive && y >= areaY - 2 && y + ROW <= areaY + areaH + 2;
				FireUi.roundRect(g, areaX, y, areaW - 4, ROW, 8, 0xFF161920);
				PhoneUi.avatar(g, this.font, areaX + 4, y + 4, 20, p.name());
				dot(g, areaX + 4, y + 4, 20, p.online());
				g.text(this.font, fit(p.name(), areaW - 80), areaX + 29, y + 5, p.online() ? FireUi.TEXT : 0xFF8A8F99, false);
				FireUi.textScaled(g, this.font, p.online() ? "Online" : "Offline", areaX + 29, y + 16, 0.7F, p.online() ? 0xFF7DEB86 : 0xFF6A6F79, false);
				callPill(g, areaX + areaW - 4 - 22, y + 7, true, p.online(), act, () -> startCall(p, true));
				callPill(g, areaX + areaW - 4 - 44, y + 7, false, p.online(), act, () -> startCall(p, false));
			}
			y += ROW + 2;
		}
		g.disableScissor();
		scrollbar(g, areaX, areaY, areaW, areaH, listScroll, maxListScroll);
	}

	// ---- Settings ----

	private void toggle(GuiGraphicsExtractor g, String id, int x, int y, boolean on, boolean active, Runnable action) {
		float k = knobs.getOrDefault(id, on ? 1.0F : 0.0F);
		k += ((on ? 1.0F : 0.0F) - k) * 0.35F;
		knobs.put(id, k);
		int w = 24;
		int h = 12;
		FireUi.roundRect(g, x, y, w, h, 6, FireUi.lerp(0xFF3A3F4A, 0xFF34C759, k));
		int kx = x + 1 + (int) (k * (w - h));
		FireUi.roundRect(g, kx, y + 1, h - 2, h - 2, 5, 0xFFFFFFFF);
		if (active) {
			hit(x - 2, y - 2, w + 4, h + 4, action);
		}
	}

	// ---- Camera, Gallery, Viewer ----

	private CameraApp.Item viewItem;
	private MediaRef viewRef;
	private String sendTo;
	private Page viewReturn = Page.GALLERY;
	private List<CameraApp.Item> gallery = new ArrayList<>();
	private long lastScan;
	private VideoPlayer player;
	private volatile byte[] viewBytes;
	private volatile String viewError = "";
	private volatile int viewGen;
	private boolean viewDone;
	private boolean sending;

	private void openGallery(String toFriend) {
		sendTo = toFriend;
		refreshGallery();
		setPage(Page.GALLERY);
	}

	private void refreshGallery() {
		MediaTextures.releasePrefix("g:");
		gallery = CameraApp.items();
		lastScan = System.currentTimeMillis();
	}

	private void back() {
		switch (page) {
			case VIEWER -> {
				MediaTextures.release("view");
				player = null;
				if (viewReturn == Page.CHAT) {
					setPage(Page.CHAT);
				} else {
					refreshGallery();
					setPage(Page.GALLERY);
				}
			}
			case PICK -> setPage(Page.VIEWER);
			case GALLERY -> {
				if (sendTo != null) {
					sendTo = null;
					setPage(Page.CHAT);
				} else {
					setPage(Page.CAMERA);
				}
			}
			default -> goHome();
		}
	}

	private void openViewerLocal(CameraApp.Item item) {
		viewItem = item;
		viewRef = null;
		viewReturn = Page.GALLERY;
		startViewLoad();
		setPage(Page.VIEWER);
	}

	private void openViewerRemote(MediaRef ref) {
		viewItem = null;
		viewRef = ref;
		viewReturn = Page.CHAT;
		startViewLoad();
		setPage(Page.VIEWER);
	}

	private static Path receivedFile(MediaRef ref, boolean thumb) {
		return CameraApp.dir().resolve("received").resolve(ref.id() + (thumb ? ".t" : ref.video() ? ".avi" : ".jpg"));
	}

	private static byte[] remoteThumbPng(MediaRef ref) throws Exception {
		Path cache = receivedFile(ref, true);
		byte[] jpeg;
		if (Files.exists(cache)) {
			jpeg = Files.readAllBytes(cache);
		} else {
			jpeg = FireNet.downloadMedia(ref.id(), true);
			Files.createDirectories(cache.getParent());
			Files.write(cache, jpeg);
		}
		return MediaImages.jpegToPng(jpeg);
	}

	private void startViewLoad() {
		final int gen = ++viewGen;
		viewBytes = null;
		viewError = "";
		viewDone = false;
		player = null;
		MediaTextures.release("view");
		final CameraApp.Item item = viewItem;
		final MediaRef ref = viewRef;
		Thread t = new Thread(() -> {
			try {
				byte[] data;
				if (item != null) {
					data = Files.readAllBytes(item.file());
				} else {
					Path cache = receivedFile(ref, false);
					if (Files.exists(cache)) {
						data = Files.readAllBytes(cache);
					} else {
						data = FireNet.downloadMedia(ref.id(), false);
						Files.createDirectories(cache.getParent());
						Files.write(cache, data);
					}
				}
				if (gen == viewGen) {
					viewBytes = data;
				}
			} catch (Throwable e) {
				if (gen == viewGen) {
					viewError = e.getMessage() == null ? "Could not load" : e.getMessage();
				}
			}
		}, "FireClient-ViewLoad");
		t.setDaemon(true);
		t.start();
	}

	private boolean viewIsVideo() {
		return viewItem != null ? viewItem.video() : viewRef != null && viewRef.video();
	}

	private void sendCurrent(String friendUuid) {
		if (viewItem == null || sending) {
			return;
		}
		sending = true;
		showToast("Sending...");
		CameraApp.send(viewItem, friendUuid, (ok, msg) -> this.minecraft.execute(() -> {
			sending = false;
			showToast(ok ? "Sent!" : msg);
			if (ok) {
				selected = friendUuid;
				openChat = friendUuid;
				sendTo = null;
				MediaTextures.release("view");
				player = null;
				setPage(Page.CHAT);
			}
		}));
	}

	private void saveReceived() {
		if (viewRef == null) {
			return;
		}
		try {
			Path from = receivedFile(viewRef, false);
			if (!Files.exists(from)) {
				showToast("Still loading...");
				return;
			}
			Path to = CameraApp.dir().resolve((viewRef.video() ? "video_recv_" : "photo_recv_") + viewRef.id() + (viewRef.video() ? ".avi" : ".jpg"));
			Files.createDirectories(to.getParent());
			Files.copy(from, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			showToast("Saved to your gallery");
		} catch (Exception e) {
			showToast("Could not save");
		}
	}

	private void drawCamera(GuiGraphicsExtractor g, boolean interactive) {
		FireUi.roundRect(g, sx, sy, sw, sh, 8, 0xFF000000);
		CameraApp.wantPreview();
		byte[] fresh = CameraApp.takePreview();
		if (fresh != null) {
			MediaTextures.put("preview", fresh);
		}
		MediaTextures.Tex preview = MediaTextures.get("preview");
		int cx = sx + sw / 2;
		if (preview != null) {
			MediaTextures.draw(g, preview, sx, sy, sw, sh);
		} else {
			FireUi.textScaled(g, this.font, "Starting camera...", cx - (int) (this.font.width("Starting camera...") * 0.8F / 2), sy + sh / 2 - 4, 0.8F, 0xFF8A8F99, false);
		}
		if (System.currentTimeMillis() - lastScan > 1000L) {
			gallery = CameraApp.items();
			lastScan = System.currentTimeMillis();
		}

		// top: mode switch, or the recording timer
		int top = sy + STATUS + 3;
		if (CameraApp.recording) {
			int secs = CameraApp.recordingMs() / 1000;
			String t = "0:" + (secs < 10 ? "0" : "") + secs + " / 0:15";
			int w = this.font.width(t) + 20;
			FireUi.roundRect(g, cx - w / 2, top, w, 13, 6, 0xAA000000);
			if ((System.currentTimeMillis() / 500L) % 2L == 0L) {
				FireUi.roundRect(g, cx - w / 2 + 5, top + 4, 5, 5, 2, 0xFFFF3B30);
			}
			g.text(this.font, t, cx - w / 2 + 14, top + 3, 0xFFFFFFFF, false);
		} else {
			String[] names = {"PHOTO", "VIDEO"};
			for (int i = 0; i < 2; i++) {
				int x = cx - 38 + i * 40;
				boolean sel = (CameraApp.mode == CameraApp.Mode.PHOTO) == (i == 0);
				FireUi.roundRect(g, x, top, 36, 13, 6, sel ? 0xFFFFFFFF : 0x88000000);
				FireUi.textScaled(g, this.font, names[i], x + (int) ((36 - this.font.width(names[i]) * 0.75F) / 2), top + 3, 0.75F, sel ? 0xFF111111 : 0xFFFFFFFF, false);
				final int idx = i;
				if (interactive) {
					hit(x, top, 36, 13, () -> CameraApp.mode = idx == 0 ? CameraApp.Mode.PHOTO : CameraApp.Mode.VIDEO);
				}
			}
		}

		// bottom: gallery, shutter, flip
		int by = sy + sh - 38;
		g.fill(sx, by - 4, sx + sw, sy + sh, 0x66000000);
		int gx = sx + 10;
		FireUi.roundRect(g, gx - 1, by + 3, 26, 26, 6, 0xFFFFFFFF);
		MediaTextures.Tex last = null;
		if (!gallery.isEmpty()) {
			CameraApp.Item first = gallery.get(0);
			last = MediaTextures.request("g:" + first.name(), () -> CameraApp.thumbPng(first));
		}
		if (last != null) {
			MediaTextures.draw(g, last, gx, by + 4, 24, 24);
		} else {
			FireUi.roundRect(g, gx, by + 4, 24, 24, 5, 0xFF222733);
		}
		if (interactive) {
			hit(gx - 1, by + 3, 26, 26, () -> openGallery(null));
		}
		int scy = by + 16;
		boolean video = CameraApp.mode == CameraApp.Mode.VIDEO;
		FireUi.roundOutline(g, cx - 16, scy - 16, 32, 32, 16, 0xFFFFFFFF);
		FireUi.roundOutline(g, cx - 15, scy - 15, 30, 30, 15, 0xFFFFFFFF);
		if (CameraApp.recording) {
			FireUi.roundRect(g, cx - 7, scy - 7, 14, 14, 3, 0xFFFF3B30);
		} else {
			FireUi.roundRect(g, cx - 11, scy - 11, 22, 22, 11, video ? 0xFFFF3B30 : 0xFFFFFFFF);
		}
		if (interactive) {
			hit(cx - 16, scy - 16, 32, 32, CameraApp::shutter);
		}
		int fx = sx + sw - 10 - 12;
		boolean flipOn = VideoFeed.flipped();
		FireUi.roundRect(g, fx - 12, scy - 12, 24, 24, 12, flipOn ? 0xFFFFFFFF : 0x88000000);
		PhoneUi.flip(g, fx, scy, flipOn ? 0xFF111111 : 0xFFFFFFFF);
		if (interactive) {
			hit(fx - 12, scy - 12, 24, 24, VideoFeed::toggleFlip);
			if (hover(fx - 12, scy - 12, 24, 24)) {
				tip("Flip camera: front view of yourself");
			}
		}
		String st = CameraApp.status();
		if (!st.isEmpty()) {
			FireUi.textScaled(g, this.font, st, cx - (int) (this.font.width(st) * 0.85F / 2), by - 14, 0.85F, 0xFFFFFFFF, true);
		}
		long age = CameraApp.flashAge();
		if (age < 220L) {
			g.fill(sx, sy, sx + sw, sy + sh, ((int) ((1.0F - age / 220.0F) * 190.0F) << 24) | 0xFFFFFF);
		}
	}

	private void drawGallery(GuiGraphicsExtractor g, boolean interactive) {
		if (frameAnim) {
			appBackground(g, "Gallery");
		}
		int top = sy + STATUS;
		if (interactive) {
			btn(g, sx + sw - 4 - 44, top + 4, 44, 14, sendTo != null ? "Cancel" : "Camera", false, this::back);
		}
		int areaX = sx + 4;
		int areaY = top + HDR + 4;
		int areaW = sw - 8;
		int areaH = sy + sh - 4 - areaY;
		if (gallery.isEmpty()) {
			FireUi.textScaled(g, this.font, "No photos or videos yet.", areaX + 2, areaY + 6, 0.8F, 0xFF8A8F99, false);
			FireUi.textScaled(g, this.font, "Use the Camera app, or press", areaX + 2, areaY + 20, 0.7F, 0xFF6A6F79, false);
			FireUi.textScaled(g, this.font, "F8 for a photo, F9 for a video.", areaX + 2, areaY + 30, 0.7F, 0xFF6A6F79, false);
			return;
		}
		int cols = 3;
		int gap = 3;
		int cw = (areaW - 3 - gap * (cols - 1)) / cols;
		int ch = (int) (cw / 0.6F);
		int rows = (gallery.size() + cols - 1) / cols;
		maxListScroll = Math.max(0, rows * (ch + gap) - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		g.enableScissor(sx, areaY, sx + sw, areaY + areaH);
		for (int i = 0; i < gallery.size(); i++) {
			CameraApp.Item item = gallery.get(i);
			int x = areaX + (i % cols) * (cw + gap);
			int y = areaY + (i / cols) * (ch + gap) - listScroll;
			if (y + ch < areaY || y > areaY + areaH) {
				continue;
			}
			boolean act = interactive && y >= areaY - 2 && y + ch <= areaY + areaH + 2;
			boolean over = act && hover(x, y, cw, ch);
			FireUi.roundRect(g, x, y, cw, ch, 5, 0xFF1C212B);
			MediaTextures.Tex t = MediaTextures.request("g:" + item.name(), () -> CameraApp.thumbPng(item));
			if (t != null) {
				MediaTextures.draw(g, t, x, y, cw, ch);
			}
			if (item.video()) {
				FireUi.roundRect(g, x + 3, y + ch - 12, 18, 9, 4, 0xAA000000);
				FireUi.textScaled(g, this.font, "VID", x + 5, y + ch - 10, 0.6F, 0xFFFFFFFF, false);
			}
			if (over) {
				FireUi.roundOutline(g, x, y, cw, ch, 5, FireUi.ACCENT);
			}
			if (act) {
				hit(x, y, cw, ch, () -> openViewerLocal(item));
			}
		}
		g.disableScissor();
		scrollbar(g, sx + 2, areaY, sw - 4, areaH, listScroll, maxListScroll);
	}

	private void drawViewer(GuiGraphicsExtractor g, boolean interactive) {
		FireUi.roundRect(g, sx, sy, sw, sh, 8, 0xFF000000);
		boolean video = viewIsVideo();
		byte[] data = viewBytes;
		if (data != null && !viewDone) {
			viewBytes = null;
			viewDone = true;
			try {
				if (video) {
					AviReader avi = AviReader.parse(data);
					if (avi == null) {
						viewError = "This video cannot be played";
					} else {
						player = new VideoPlayer(avi);
					}
				} else {
					MediaTextures.put("view", MediaImages.jpegToPng(data));
				}
			} catch (Throwable e) {
				viewError = "Could not open the picture";
			}
		}
		if (player != null) {
			byte[] png = player.update();
			if (png != null) {
				MediaTextures.put("view", png);
			}
		}
		MediaTextures.Tex t = MediaTextures.get("view");
		int cx = sx + sw / 2;
		if (t != null) {
			MediaTextures.draw(g, t, sx, sy, sw, sh);
			if (interactive && player != null) {
				hit(sx, sy, sw, sh, () -> player.toggle());
			}
		} else {
			String text = viewError.isEmpty() ? "Loading..." : viewError;
			FireUi.textScaled(g, this.font, fit(text, (int) ((sw - 12) / 0.8F)), sx + 6, sy + sh / 2 - 4, 0.8F, viewError.isEmpty() ? 0xFF8A8F99 : 0xFFFF7B72, false);
		}
		if (player != null && !player.playing()) {
			FireUi.roundRect(g, cx - 12, sy + sh / 2 - 12, 24, 24, 12, 0xAA000000);
			g.fill(cx - 3, sy + sh / 2 - 6, cx - 1, sy + sh / 2 + 6, 0xFFFFFFFF);
			g.fill(cx + 1, sy + sh / 2 - 6, cx + 3, sy + sh / 2 + 6, 0xFFFFFFFF);
		}
		if (interactive) {
			btn(g, sx + 4, sy + STATUS + 4, 16, 14, "<", false, this::back);
		}
		// bottom bar
		g.fill(sx, sy + sh - 26, sx + sw, sy + sh, 0x99000000);
		if (player != null) {
			int w = (int) ((sw - 12) * (player.positionMs() / (float) Math.max(1, player.avi().durationMs())));
			g.fill(sx + 6, sy + sh - 28, sx + sw - 6, sy + sh - 27, 0x66FFFFFF);
			g.fill(sx + 6, sy + sh - 28, sx + 6 + w, sy + sh - 27, 0xFFFFFFFF);
		}
		if (interactive) {
			int by = sy + sh - 22;
			if (viewItem != null) {
				btn(g, sx + 6, by, (sw - 16) / 2, 16, sendTo != null || sending ? "Send" : "Send to...", true, () -> {
					if (sendTo != null) {
						sendCurrent(sendTo);
					} else {
						setPage(Page.PICK);
					}
				});
				btn(g, sx + 10 + (sw - 16) / 2, by, (sw - 16) / 2, 16, "Delete", false, () -> {
					CameraApp.delete(viewItem);
					back();
				});
			} else {
				btn(g, sx + 6, by, sw - 12, 16, "Save to gallery", true, this::saveReceived);
			}
		}
	}

	private void drawPick(GuiGraphicsExtractor g, boolean interactive) {
		if (frameAnim) {
			appBackground(g, "Send to");
		}
		int top = sy + STATUS;
		if (interactive) {
			btn(g, sx + sw - 4 - 44, top + 4, 44, 14, "Cancel", false, this::back);
		}
		List<FireNet.Profile> friends = sortedFriends();
		int areaX = sx + 2;
		int areaY = top + HDR + 4;
		int areaW = sw - 4;
		int areaH = sy + sh - 4 - areaY;
		if (friends.isEmpty()) {
			FireUi.textScaled(g, this.font, "Add friends in Messenger first.", areaX + 6, areaY + 6, 0.8F, 0xFF8A8F99, false);
			return;
		}
		maxListScroll = Math.max(0, friends.size() * (ROW + 2) - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		g.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		int y = areaY - listScroll;
		for (FireNet.Profile p : friends) {
			if (y + ROW > areaY && y < areaY + areaH) {
				boolean act = interactive && y >= areaY - 2 && y + ROW <= areaY + areaH + 2;
				boolean over = act && hover(areaX, y, areaW - 4, ROW);
				float t = FireUi.hoverAnim(areaX, y, areaW - 4, ROW, over);
				FireUi.roundRect(g, areaX, y, areaW - 4, ROW, 8, FireUi.lerp(0xFF161920, 0xFF1F232C, t));
				PhoneUi.avatar(g, this.font, areaX + 4, y + 4, 20, p.name());
				dot(g, areaX + 4, y + 4, 20, p.online());
				g.text(this.font, fit(p.name(), areaW - 40), areaX + 29, y + 10, p.online() ? FireUi.TEXT : 0xFF8A8F99, false);
				if (act) {
					hit(areaX, y, areaW - 4, ROW, () -> sendCurrent(p.uuid()));
				}
			}
			y += ROW + 2;
		}
		g.disableScissor();
		scrollbar(g, areaX, areaY, areaW, areaH, listScroll, maxListScroll);
	}

	private static final String[] HUD_POS = {"Bottom right", "Bottom left", "Top right", "Top left"};
	private static final String[] HUD_SIZE = {"Small", "Medium", "Large"};

	private void drawSettings(GuiGraphicsExtractor g, boolean interactive) {
		if (frameAnim) {
			appBackground(g, "Settings");
		}
		ModConfig cfg = ModConfig.get();
		int x = sx + 4;
		int w = sw - 8 - 3;
		int areaY = sy + STATUS + HDR + 3;
		int areaH = sy + sh - 4 - areaY;
		int rowH = 32;
		int total = 6 * rowH + 26;
		maxListScroll = Math.max(0, total - areaH);
		listScroll = Math.max(0, Math.min(maxListScroll, listScroll));
		g.enableScissor(sx, areaY, sx + sw, areaY + areaH);
		int y = areaY - listScroll;

		boolean act = interactive && y >= areaY - 4 && y + 30 <= areaY + areaH + 4;
		settingRow(g, x, y, w, "Do Not Disturb", "No notifications or ringing");
		toggle(g, "dnd", x + w - 30, y + 9, cfg.phoneDnd, act, () -> {
			cfg.phoneDnd = !cfg.phoneDnd;
			ModConfig.save();
		});
		y += rowH;
		act = interactive && y >= areaY - 4 && y + 30 <= areaY + areaH + 4;
		settingRow(g, x, y, w, "Accept calls", "Off: callers get busy");
		toggle(g, "accept", x + w - 30, y + 9, cfg.phoneAcceptCalls, act, () -> {
			cfg.phoneAcceptCalls = !cfg.phoneAcceptCalls;
			ModConfig.save();
		});
		y += rowH;
		act = interactive && y >= areaY - 4 && y + 30 <= areaY + areaH + 4;
		settingRow(g, x, y, w, "Notification position", POS_NAMES[cfg.phoneNotifPos]);
		if (act) {
			btn(g, x + w - 6 - 26, y + 7, 26, 16, ">", false, () -> {
				cfg.phoneNotifPos = (cfg.phoneNotifPos + 1) % 4;
				ModConfig.save();
			});
		}
		y += rowH;
		act = interactive && y >= areaY - 4 && y + 30 <= areaY + areaH + 4;
		settingRow(g, x, y, w, "Pin phone on screen", "Always visible while you play");
		toggle(g, "dock", x + w - 30, y + 9, cfg.phoneDocked, act, () -> {
			cfg.phoneDocked = !cfg.phoneDocked;
			ModConfig.save();
		});
		y += rowH;
		act = interactive && y >= areaY - 4 && y + 30 <= areaY + areaH + 4;
		settingRow(g, x, y, w, "Pinned position", HUD_POS[cfg.phoneHudPos]);
		if (act) {
			btn(g, x + w - 6 - 26, y + 7, 26, 16, ">", false, () -> {
				cfg.phoneHudPos = (cfg.phoneHudPos + 1) % 4;
				ModConfig.save();
			});
		}
		y += rowH;
		act = interactive && y >= areaY - 4 && y + 30 <= areaY + areaH + 4;
		settingRow(g, x, y, w, "Pinned size", HUD_SIZE[cfg.phoneHudSize]);
		if (act) {
			btn(g, x + w - 6 - 26, y + 7, 26, 16, ">", false, () -> {
				cfg.phoneHudSize = (cfg.phoneHudSize + 1) % 3;
				ModConfig.save();
			});
		}
		y += rowH;
		act = interactive && y >= areaY - 4 && y + 18 <= areaY + areaH + 4;
		if (act) {
			btn(g, x, y + 2, w, 16, "Send test notification", true, () -> {
				if (cfg.phoneDnd) {
					showToast("Do Not Disturb is on");
				} else {
					PhoneUi.pushMessage("Messenger", "FireClient: this is a test", "FireClient");
				}
			});
		}
		g.disableScissor();
		scrollbar(g, sx + 2, areaY, sw - 4, areaH, listScroll, maxListScroll);
	}

	private void settingRow(GuiGraphicsExtractor g, int x, int y, int w, String title, String sub) {
		FireUi.roundRect(g, x, y, w, 30, 8, 0xFF161920);
		g.text(this.font, fit(title, w - 44), x + 6, y + 6, FireUi.TEXT, false);
		FireUi.textScaled(g, this.font, fit(sub, (int) ((w - 44) / 0.7F)), x + 6, y + 18, 0.7F, 0xFF6A6F79, false);
	}

	/** Tiny preview of where notifications will appear. */
	private void mini(GuiGraphicsExtractor g, int x, int y, int w, int pos) {
		int h = Math.min(56, sy + sh - 6 - y);
		if (h < 24) {
			return;
		}
		FireUi.roundRect(g, x + w / 2 - 22, y, 44, h, 4, 0xFF1A1D24);
		FireUi.roundOutline(g, x + w / 2 - 22, y, 44, h, 4, 0xFF3A3F4A);
		int bw2 = 22;
		int bx2 = switch (pos) {
			case 1 -> x + w / 2 - 22 + 2;
			case 2 -> x + w / 2 + 22 - bw2 - 2;
			default -> x + w / 2 - bw2 / 2;
		};
		int by2 = pos == 3 ? y + h - 8 : y + 2;
		FireUi.roundRect(g, bx2, by2, bw2, 6, 3, FireUi.ACCENT);
	}

	// ---- Call page ----

	private void circle(GuiGraphicsExtractor g, int cx, int cy, int d, int color, Runnable action) {
		boolean over = hover(cx - d / 2, cy - d / 2, d, d);
		float t = FireUi.hoverAnim(cx - d / 2, cy - d / 2, d, d, over);
		FireUi.roundRect(g, cx - d / 2, cy - d / 2, d, d, d / 2, FireUi.lerp(color, 0xFFFFFFFF, t * 0.18F));
		hit(cx - d / 2, cy - d / 2, d, d, action);
	}

	private void drawCallPage(GuiGraphicsExtractor g) {
		long age = System.currentTimeMillis() - callViewAt;
		float in = PhoneUi.ease(age / 300.0F);
		int slide = (int) ((1.0F - in) * sh);
		g.enableScissor(sx, sy, sx + sw, sy + sh);
		int top = sy + slide;
		boolean video = CallManager.video;
		boolean active = CallManager.state == CallManager.State.ACTIVE;
		boolean ringing = CallManager.state == CallManager.State.OUTGOING;
		int cx = sx + sw / 2;

		// the other person's camera fills the phone screen
		boolean picture = false;
		if (video && active && VideoFeed.peerCamOn && VideoFeed.hasPeerPicture()) {
			FireUi.roundRect(g, sx, top, sw, sh, 8, 0xFF000000);
			picture = VideoFeed.drawPeer(g, sx, top, sw, sh);
			if (picture && VideoFeed.peerPaused) {
				g.fill(sx, top, sx + sw, top + sh, 0xAA000000);
				String t = "Camera paused";
				FireUi.textScaled(g, this.font, t, cx - (int) (this.font.width(t) * 0.9F / 2), top + sh / 2 - 8, 0.9F, 0xFFFFFFFF, true);
				String t2 = "their phone is open";
				FireUi.textScaled(g, this.font, t2, cx - (int) (this.font.width(t2) * 0.7F / 2), top + sh / 2 + 4, 0.7F, 0xFFB0B5BF, false);
			}
		}
		String name = CallManager.peerName == null ? "" : CallManager.peerName;
		String status = active ? PhoneUi.duration(CallManager.activeSeconds()) : "Calling...";
		if (picture) {
			g.fill(sx, top, sx + sw, top + STATUS + 22, 0x66000000);
			g.text(this.font, fit(name, sw - 50), sx + 24, top + STATUS + 3, FireUi.TEXT, true);
			FireUi.textScaled(g, this.font, status, sx + 24, top + STATUS + 14, 0.8F, 0xFFD0D4DC, false);
		} else {
			FireUi.roundGradient(g, sx, top, sw, sh, 8, video ? 0xFF0B0D12 : 0xFF151A26, video ? 0xFF1A1F2B : 0xFF2A1408);
			int avatarSize = video ? 40 : 48;
			int ay = top + STATUS + 24;
			if (ringing) {
				float pulse = (System.currentTimeMillis() % 1400L) / 1400.0F;
				int a = (int) ((1.0F - pulse) * 110.0F);
				int grow = (int) (pulse * 14.0F);
				FireUi.roundOutline(g, cx - avatarSize / 2 - grow, ay - grow, avatarSize + grow * 2, avatarSize + grow * 2, avatarSize / 3 + grow, (a << 24) | 0xFF8A1A);
			}
			PhoneUi.avatar(g, this.font, cx - avatarSize / 2, ay, avatarSize, name);
			FireUi.textScaled(g, this.font, name, cx - (int) (this.font.width(name) * 1.3F / 2), ay + avatarSize + 8, 1.3F, FireUi.TEXT, true);
			FireUi.textScaled(g, this.font, status, cx - (int) (this.font.width(status) * 0.95F / 2), ay + avatarSize + 24, 0.95F, 0xFFB0B5BF, false);
			String kind = (video ? "Video call" : "Voice call") + " - " + switch (VoiceChat.status) {
				case LIVE -> "voice connected";
				case NO_MIC -> "no microphone";
				case FAILED -> "voice failed";
				case CONNECTING -> active ? "connecting voice..." : "";
				default -> "";
			};
			FireUi.textScaled(g, this.font, kind, cx - (int) (this.font.width(kind) * 0.7F / 2), ay + avatarSize + 36, 0.7F,
					VoiceChat.status == VoiceChat.Status.FAILED || VoiceChat.status == VoiceChat.Status.NO_MIC ? 0xFFFF7B72 : 0xFF6A6F79, false);
			if (VoiceChat.status == VoiceChat.Status.FAILED && !VoiceChat.lastError.isEmpty()) {
				String why = fit(VoiceChat.lastError, (int) ((sw - 12) / 0.6F));
				FireUi.textScaled(g, this.font, why, cx - (int) (this.font.width(why) * 0.6F / 2), ay + avatarSize + 47, 0.6F, 0xFF8A8F99, false);
			}
			if (video && active) {
				String cam = !VideoFeed.peerCamOn ? "their camera is off" : VideoFeed.hasPeerPicture() ? "" : "waiting for their camera...";
				if (!cam.isEmpty()) {
					FireUi.textScaled(g, this.font, cam, cx - (int) (this.font.width(cam) * 0.7F / 2), ay + avatarSize + 58, 0.7F, 0xFF8A8F99, false);
				}
			}
		}
		if (System.currentTimeMillis() - VoiceChat.peerAt < 250L && VoiceChat.peerLevel > 0.04F && !picture) {
			int avatarSize = video ? 40 : 48;
			int grow = (int) (Math.min(1.0F, VoiceChat.peerLevel) * 6.0F) + 2;
			int ay = top + STATUS + 24;
			FireUi.roundOutline(g, cx - avatarSize / 2 - grow, ay - grow, avatarSize + grow * 2, avatarSize + grow * 2, avatarSize / 3 + grow, 0xCC34C759);
		}

		// your own camera preview + hint
		if (video && active) {
			int pw = 34;
			int ph = 56;
			int px = sx + sw - pw - 5;
			int py = top + STATUS + 4;
			FireUi.roundRect(g, px - 1, py - 1, pw + 2, ph + 2, 5, 0xFF3A3F4A);
			boolean selfPic = !CallManager.cameraOff && VideoFeed.drawSelf(g, px, py, pw, ph);
			if (!selfPic) {
				FireUi.roundRect(g, px, py, pw, ph, 4, 0xFF222733);
				String off = CallManager.cameraOff ? "off" : "You";
				FireUi.textScaled(g, this.font, off, px + (int) ((pw - this.font.width(off) * 0.7F) / 2), py + ph / 2 - 3, 0.7F, 0xFF8A8F99, false);
			}
			if (!CallManager.cameraOff && !VideoFeed.hookActive()) {
				String hint = "Close the phone to share your camera";
				FireUi.textScaled(g, this.font, fit(hint, (int) ((sw - 8) / 0.6F)), cx - (int) (Math.min(this.font.width(hint), (sw - 8) / 0.6F) * 0.6F / 2), top + sh - 56, 0.6F, picture ? 0xFFFFFFFF : 0xFF8A8F99, picture);
			}
		}
		if (!VideoFeed.error.isEmpty() && video) {
			String er = fit(VideoFeed.error, (int) ((sw - 8) / 0.6F));
			FireUi.textScaled(g, this.font, er, sx + 6, top + sh - 66, 0.6F, 0xFFFF7B72, false);
		}
		if (!CallManager.muted && VoiceChat.micLevel > 0.02F) {
			int barW = (int) (Math.min(1.0F, VoiceChat.micLevel) * (sw - 40));
			FireUi.roundRect(g, sx + 20, top + sh - 49, barW, 3, 1, 0xFF34C759);
		}

		int by2 = top + sh - 30;
		int slots = video ? 5 : 3;
		int gap = sw / slots;
		int x1 = sx + gap;
		circle(g, x1, by2, 22, CallManager.muted ? 0xFFFFFFFF : 0xFF3A3F4A, CallManager::toggleMute);
		mic(g, x1, by2, CallManager.muted);
		int endX;
		if (video) {
			int x2 = sx + gap * 2;
			circle(g, x2, by2, 22, CallManager.cameraOff ? 0xFFFFFFFF : 0xFF3A3F4A, CallManager::toggleCamera);
			PhoneUi.camera(g, x2, by2, CallManager.cameraOff ? 0xFF111111 : 0xFFFFFFFF);
			int x3 = sx + gap * 3;
			circle(g, x3, by2, 22, VideoFeed.flipped() ? 0xFFFFFFFF : 0xFF3A3F4A, CallManager::flipCamera);
			PhoneUi.flip(g, x3, by2, VideoFeed.flipped() ? 0xFF111111 : 0xFFFFFFFF);
			if (hover(x3 - 11, by2 - 11, 22, 22)) {
				tip("Flip camera: see your own face");
			}
			endX = sx + gap * 4;
		} else {
			endX = sx + gap * 2;
		}
		circle(g, endX, by2, 26, PhoneUi.RED, CallManager::declineOrHangup);
		PhoneUi.handsetDown(g, endX, by2, 2, 0xFFFFFFFF);
		g.disableScissor();
		btn(g, sx + 4, top + STATUS + 4, 16, 14, "<", false, () -> callView = false);
		if (hover(sx + 4, top + STATUS + 4, 16, 14)) {
			tip("Back to phone (call continues)");
		}
	}

	private void mic(GuiGraphicsExtractor g, int cx, int cy, boolean off) {
		int c = off ? 0xFF111111 : 0xFFFFFFFF;
		FireUi.roundRect(g, cx - 2, cy - 6, 5, 8, 2, c);
		g.fill(cx - 4, cy - 2, cx - 3, cy + 2, c);
		g.fill(cx + 4, cy - 2, cx + 5, cy + 2, c);
		g.fill(cx - 3, cy + 2, cx + 5, cy + 3, c);
		g.fill(cx, cy + 3, cx + 1, cy + 6, c);
		if (off) {
			for (int i = 0; i < 12; i++) {
				g.fill(cx - 6 + i, cy + 6 - i, cx - 5 + i, cy + 7 - i, PhoneUi.RED);
			}
		}
	}

	// ---- input ----

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (animating()) {
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int dir = scrollY < 0 ? 1 : -1;
		if (page == Page.CHAT) {
			chatScroll = Math.max(0, Math.min(maxChatScroll, chatScroll - dir * 20));
		} else {
			listScroll = Math.max(0, Math.min(maxListScroll, listScroll + dir * 20));
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == com.fireclient.mod.client.Keys.enter() || key == com.fireclient.mod.client.Keys.numpadEnter()) {
			if (chatBox.isFocused() && page == Page.CHAT) {
				send();
				return true;
			}
			if (addBox.isFocused() && page == Page.MSGS) {
				addFriend();
				return true;
			}
		}
		if (key == com.fireclient.mod.client.Keys.code("KEY_ESCAPE", 256)) {
			if (callView) {
				callView = false;
			} else if (page == Page.VIEWER || page == Page.GALLERY || page == Page.PICK) {
				back();
			} else if (page == Page.CHAT) {
				setPage(Page.MSGS);
				selected = null;
				openChat = null;
			} else if (page != Page.HOME) {
				goHome();
			} else {
				this.onClose();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
