package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.ScreenNav;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.pets.PetModels;
import com.fireclient.mod.client.pets.PetSpec;
import com.fireclient.mod.client.pets.PetTexture;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PetsScreen extends FireScreen {
	private final Screen parent;

	public PetsScreen(Screen parent) {
		super("Pets");
		this.parent = parent;
	}

	private int panelW() {
		return Math.min(this.width - 20, 400);
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, (this.width - panelW()) / 2, 10, panelW(), 250);
	}

	private void changed() {
		ModConfig.save();
		FireNet.pushFx();
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		ModConfig c = ModConfig.get();
		int x = (this.width - panelW()) / 2 + 10;
		int w = panelW() - 20;
		int y = 18;
		text(g, "PETS", x, y, FireUi.TEXT);
		boolean on = Modules.flag("pets", true);
		btn(g, x + w - 70, y - 4, 70, 16, on ? "Pets: ON" : "Pets: OFF", false, () -> Modules.setFlag("pets", !Modules.flag("pets", true)));
		y += 16;

		int chipW = 78;
		for (int i = 0; i <= PetSpec.TYPES.length; i++) {
			int cx = x + (i % 3) * (chipW + 3);
			int cy = y + (i / 3) * 21;
			String id = i == 0 ? "" : PetSpec.TYPES[i - 1];
			boolean sel = id.equals(c.petType == null ? "" : c.petType);
			g.fill(cx, cy, cx + chipW, cy + 18, sel ? 0xFF2A2F3A : CARD);
			g.outline(cx, cy, chipW, 18, sel ? FireUi.ACCENT : LINE);
			text(g, fit(i == 0 ? "None" : PetSpec.TYPE_NAMES[i - 1], chipW - 8), cx + 5, cy + 5, FireUi.TEXT);
			hit(cx, cy, chipW, 18, () -> {
				if (!id.equals(c.petType)) {
					c.petType = id;
					c.petColor1 = -1;
					c.petColor2 = -1;
				}
				changed();
			});
		}
		drawPreview(g, x + 3 * (chipW + 3) + 2, y, w - 3 * (chipW + 3) - 2, 60);
		y += 68;

		PetModels.Def def = PetModels.def(c.petType);
		int def1 = def == null ? 0xC68642 : def.defC1;
		int def2 = def == null ? 0x8D5524 : def.defC2;
		swatches(g, x, y, "Body", c.petColor1 < 0 ? def1 : c.petColor1, v -> c.petColor1 = v);
		btn(g, x + w - 50, y - 1, 50, 15, "Reset", false, () -> {
			c.petColor1 = -1;
			c.petColor2 = -1;
			changed();
		});
		y += 18;
		swatches(g, x, y, "Accent", c.petColor2 < 0 ? def2 : c.petColor2, v -> c.petColor2 = v);
		y += 18;
		swatches(g, x, y, "Hat", c.petHatColor, v -> c.petHatColor = v);
		y += 20;

		int hw = (w - 3 * (PetSpec.HATS.length - 1)) / PetSpec.HATS.length;
		for (int i = 0; i < PetSpec.HATS.length; i++) {
			int cx = x + i * (hw + 3);
			String id = PetSpec.HATS[i];
			boolean sel = id.equals(c.petHat == null ? "" : c.petHat);
			g.fill(cx, y, cx + hw, y + 18, sel ? 0xFF2A2F3A : CARD);
			g.outline(cx, y, hw, 18, sel ? FireUi.ACCENT : LINE);
			text(g, fit(PetSpec.HAT_NAMES[i], hw - 6), cx + 4, y + 5, id.equals("santa") ? 0xFFFF6A6A : FireUi.TEXT);
			hit(cx, y, hw, 18, () -> {
				c.petHat = id;
				if (id.equals("santa")) {
					c.petHatColor = PetSpec.RED;
				}
				changed();
			});
		}
		y += 24;

		text(g, "Size " + c.petScale + "%", x, y + 4, FireUi.TEXT);
		btn(g, x + 70, y, 18, 16, "-", false, () -> {
			c.petScale = Math.max(50, c.petScale - 10);
			changed();
		});
		btn(g, x + 92, y, 18, 16, "+", false, () -> {
			c.petScale = Math.min(200, c.petScale + 10);
			changed();
		});
		boolean perches = def != null && def.perch;
		if (perches) {
			btn(g, x + 130, y, w - 130, 16, "Lands on: " + PetSpec.PERCH_NAMES[c.petPerch], false, () -> {
				c.petPerch = (c.petPerch + 1) % PetSpec.PERCH_NAMES.length;
				changed();
			});
		}
		y += 22;
		btn(g, x, y, 70, 16, "< Back", false, this::onClose);
		btn(g, x + 76, y, w - 76, 16, "Santa hat in December: " + (c.petXmas ? "ON" : "OFF"), false, () -> {
			c.petXmas = !c.petXmas;
			changed();
		});
	}

	private void swatches(GuiGraphicsExtractor g, int x, int y, String label, int current, java.util.function.IntConsumer set) {
		text(g, label, x, y + 3, FireUi.TEXT);
		for (int i = 0; i < PetSpec.PALETTE.length; i++) {
			int sx = x + 44 + i * 15;
			int col = PetSpec.PALETTE[i];
			g.fill(sx, y, sx + 13, y + 13, 0xFF000000 | col);
			if ((current & 0xFFFFFF) == col) {
				g.outline(sx - 1, y - 1, 15, 15, 0xFFFFFFFF);
			}
			hit(sx, y, 13, 13, () -> {
				set.accept(col);
				changed();
			});
		}
	}

	/** Flat side view of the pet, drawn from its cubes. */
	private void drawPreview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, 0xFF20242C);
		ModConfig c = ModConfig.get();
		PetModels.Def d = PetModels.def(c.petType);
		if (d == null) {
			return;
		}
		PetSpec spec = new PetSpec(c.petType, c.petColor1, c.petColor2, c.petHat == null ? "" : c.petHat, c.petHatColor, 100, 0);
		int[] pal = PetTexture.palette(d, spec);
		List<float[]> cubes = new ArrayList<>(PetModels.cubes(d, spec.hat()));
		cubes.sort(Comparator.comparingDouble((float[] a) -> -Math.abs(a[0] + a[3] / 2.0F)));
		float k = Math.min((w - 8) / 24.0F, (h - 6) / (d.height + 4.0F));
		float cx = x + w / 2.0F;
		float base = y + h - 3;
		for (float[] q : cubes) {
			int x0 = Math.round(cx + q[2] * k);
			int x1 = Math.round(cx + (q[2] + q[5]) * k);
			int y0 = Math.round(base - (q[1] + q[4]) * k);
			int y1 = Math.round(base - q[1] * k);
			g.fill(Math.min(x0, x1), y0, Math.max(x0 + 1, x1), Math.max(y0 + 1, y1), 0xFF000000 | pal[(int) q[6] & 15]);
		}
	}

	@Override
	public void onClose() {
		ScreenNav.set(this.minecraft, parent);
	}
}
