package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.ui.CoinFx;
import com.fireclient.mod.client.ui.FireUi;
import com.fireclient.mod.client.ui.MenuSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Random;

public final class WheelScreen extends FireScreen {
	private static final int[] VALUES = {10, 1, 5, 10, 100, 1, 1000, 10, 5, 2000, 10, 1};
	private static final int[] WEIGHTS = {40, 20, 20, 40, 12, 20, 6, 40, 20, 2, 40, 20};
	private static final float SEG = 360.0F / VALUES.length;
	private static final float WAIT_SPEED = 720.0F;

	private final FireScreen parent;
	private final int[] labels = VALUES.clone();
	private final Random rng = new Random();

	private boolean spinning;
	private boolean waiting;
	private boolean done;
	private String error;

	private float angle;
	private float from;
	private float to;
	private long animStart;
	private long animMs;
	private long lastFrame;
	private int lastSegment;
	private int winner = -1;

	public WheelScreen(FireScreen parent) {
		super("Weekly Wheel");
		this.parent = parent;
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		int w = Math.min(this.width - 16, 260);
		panel(g, (this.width - w) / 2, 26, w, this.height - 32);
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		int cx = this.width / 2;
		g.text(this.font, "WEEKLY WHEEL", cx - this.font.width("WEEKLY WHEEL") / 2, 10, FireUi.TEXT, true);
		coinChip(g, this.width - 22, 10);

		animate();

		int radius = Math.max(40, Math.min(105, (this.height - 100) / 2));
		int cy = 36 + radius + 6;
		drawWheel(g, cx, cy, radius);

		int by = this.height - 48;
		if (!spinning && !done) {
			if (FireNet.online()) {
				btn(g, cx - 60, by, 120, 20, "SPIN", true, this::startSpin);
			}
		} else {
			String label = done ? (error == null ? "+" + FireNet.lastWheelWin + " Firecoins!" : "Failed") : "Spinning...";
			g.text(this.font, label, cx - this.font.width(label) / 2, by + 6, 0xFFFFD34D, true);
		}
		if (!spinning) {
			btn(g, cx - 40, this.height - 24, 80, 14, "< Back", false,
					() -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent));
		}
	}

	private void animate() {
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - lastFrame) / 1000.0F);
		lastFrame = now;
		if (!spinning) {
			return;
		}
		if (waiting) {
			angle += WAIT_SPEED * dt;
		} else {
			float t = Math.min(1.0F, (now - animStart) / (float) animMs);
			float u = 1.0F - t;
			angle = from + (to - from) * (1.0F - u * u * u);
			if (t >= 1.0F) {
				spinning = false;
				done = true;
				MenuSounds.win();
				showToast("+" + FireNet.lastWheelWin + " Firecoins!");
				int radius = Math.max(40, Math.min(105, (this.height - 100) / 2));
				CoinFx.launch(this.width / 2.0F, 42.0F + radius, Math.min(Math.max(FireNet.lastWheelWin, 1), 10), FireNet.lastWheelWin);
			}
		}
		// the pointer clicks every time a new slice passes under it
		int segment = (int) Math.floor(angle / SEG);
		if (segment != lastSegment) {
			lastSegment = segment;
			MenuSounds.tick();
		}
	}

	private static int segmentColor(int i, int value) {
		if (value >= 1000) {
			return 0xFFE0B020;
		}
		if (value >= 100) {
			return 0xFF9B3FD6;
		}
		return i % 2 == 0 ? 0xFFE8541A : 0xFF2A303D;
	}

	/** A round wheel drawn row by row at half-pixel size so the edge stays smooth. Slice 0 starts at the top. */
	private void drawWheel(GuiGraphicsExtractor g, int cx, int cy, int radius) {
		FireUi.glow(g, cx - radius - 4, cy - radius - 4, radius * 2 + 8, radius * 2 + 8, radius + 4, FireUi.ACCENT, 1.0F);
		g.pose().pushMatrix();
		g.pose().translate((float) cx, (float) cy);
		g.pose().scale(0.5F, 0.5F);
		int r = radius * 2;
		for (int y = -r - 6; y < r + 6; y++) {
			int runStart = 0;
			int runColor = 0;
			for (int x = -r - 6; x <= r + 6; x++) {
				int color = x == r + 6 ? 0 : pixel(x + 0.5F, y + 0.5F, r);
				if (color != runColor) {
					if (runColor != 0) {
						g.fill(runStart, y, x, y + 1, runColor);
					}
					runStart = x;
					runColor = color;
				}
			}
		}
		g.pose().popMatrix();

		for (int i = 0; i < labels.length; i++) {
			double a = Math.toRadians(angle + (i + 0.5F) * SEG);
			String text = String.valueOf(labels[i]);
			float scale = radius < 70 ? 0.6F : 0.85F;
			float lx = cx + (float) Math.sin(a) * radius * 0.74F - this.font.width(text) * scale / 2.0F;
			float ly = cy - (float) Math.cos(a) * radius * 0.74F - 4.0F * scale;
			FireUi.textScaled(g, this.font, text, Math.round(lx), Math.round(ly), scale, FireUi.TEXT, true);
		}

		FireUi.roundRect(g, cx - 12, cy - 12, 24, 24, 12, 0xFF101218);
		FireUi.roundOutline(g, cx - 12, cy - 12, 24, 24, 12, 0xFFFFD34D);
		FireUi.flame(g, cx - 4, cy - 5, 1);

		int top = cy - radius - 7;
		for (int i = 0; i < 10; i++) {
			int half = 6 - i * 6 / 10;
			g.fill(cx - half - 1, top + i, cx + half + 1, top + i + 1, 0xFF101218);
			g.fill(cx - half, top + i, cx + half, top + i + 1, 0xFFFFFFFF);
		}
	}

	private int pixel(float x, float y, int r) {
		float d = (float) Math.sqrt(x * x + y * y);
		if (d > r + 6) {
			return 0;
		}
		if (d > r) {
			return 0xFFFFD34D;
		}
		float screen = (float) Math.toDegrees(Math.atan2(x, -y));
		float a = (((screen - angle) % 360.0F) + 360.0F) % 360.0F;
		int i = Math.min(labels.length - 1, (int) (a / SEG));
		if (a - i * SEG < 0.9F) {
			return 0xFFFFE9A8;
		}
		int color = segmentColor(i, labels[i]);
		if (done && error == null && i == winner) {
			color = FireUi.lerp(color, 0xFFFFFFFF, 0.2F + 0.2F * (float) Math.sin(System.currentTimeMillis() / 120.0));
		}
		return d > r * 0.9F ? FireUi.lerp(color, 0xFF000000, 0.18F) : color;
	}

	private void startSpin() {
		if (spinning || done) {
			return;
		}
		spinning = true;
		waiting = true;
		error = null;
		FireNet.spinWheel((ok, msg) -> this.minecraft.execute(() -> {
			waiting = false;
			if (!ok) {
				error = msg;
				spinning = false;
				done = true;
				showToast(msg);
				return;
			}
			String id;
			try {
				id = FireNet.myUuid();
			} catch (RuntimeException e) {
				id = null;
			}
			if (id != null) {
				ModConfig.get().wheelWeeks.put(id, currentWeekKey());
				ModConfig.save();
			}
			int won = FireNet.lastWheelWin;

			// pick a slice that really says what the server gave
			java.util.List<Integer> matches = new java.util.ArrayList<>();
			for (int i = 0; i < labels.length; i++) {
				if (labels[i] == won) {
					matches.add(i);
				}
			}
			if (matches.isEmpty()) {
				winner = rng.nextInt(labels.length);
				labels[winner] = won;
			} else {
				winner = matches.get(rng.nextInt(matches.size()));
			}
			float stop = 360.0F - (winner + 0.5F) * SEG + (rng.nextFloat() - 0.5F) * SEG * 0.7F;
			float delta = (((stop - angle) % 360.0F) + 360.0F) % 360.0F + 360.0F * 4;
			from = angle;
			to = angle + delta;
			// ease-out starts at the same speed the wheel already has
			animMs = (long) (3000.0F * delta / WAIT_SPEED);
			animStart = System.currentTimeMillis();
			CoinFx.begin(FireNet.coins - won);
		}));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return !spinning;
	}
}
