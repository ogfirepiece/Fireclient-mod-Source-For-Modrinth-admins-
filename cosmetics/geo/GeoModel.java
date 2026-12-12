package com.fireclient.mod.client.cosmetics.geo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GeoModel {
	public static final float ROT_X = -1.0F;
	public static final float ROT_Y = 1.0F;
	public static final float ROT_Z = -1.0F;
	public static final float POS_X = 1.0F;
	public static final float POS_Y = -1.0F;
	public static final float POS_Z = 1.0F;
	private static final float RAD = (float) (Math.PI / 180.0);

	private static final class Bone {
		String name;
		String parent;
		float[] pivot = {0, 0, 0};
		float[] rot = {0, 0, 0};
		JsonArray cubes;
		boolean mirror;
		List<String> path;
	}

	public final ModelPart root;
	public final Map<String, ModelPart> bones;

	private GeoModel(ModelPart root, Map<String, ModelPart> bones) {
		this.root = root;
		this.bones = bones;
	}

	public static GeoModel parse(JsonObject file) {
		try {
			return build(file);
		} catch (RuntimeException e) {
			com.fireclient.mod.FireClientMod.LOGGER.warn("Bad geo model", e);
			return null;
		}
	}

	private static GeoModel build(JsonObject file) {
		JsonObject geo = null;
		int texW = 64;
		int texH = 64;
		if (file.has("minecraft:geometry") && file.get("minecraft:geometry").isJsonArray()) {
			JsonArray arr = file.getAsJsonArray("minecraft:geometry");
			if (arr.isEmpty()) {
				return null;
			}
			geo = arr.get(0).getAsJsonObject();
			if (geo.has("description")) {
				JsonObject d = geo.getAsJsonObject("description");
				texW = d.has("texture_width") ? d.get("texture_width").getAsInt() : texW;
				texH = d.has("texture_height") ? d.get("texture_height").getAsInt() : texH;
			}
		} else {
			for (Map.Entry<String, JsonElement> e : file.entrySet()) {
				if (e.getKey().startsWith("geometry.") && e.getValue().isJsonObject()) {
					geo = e.getValue().getAsJsonObject();
					texW = geo.has("texturewidth") ? geo.get("texturewidth").getAsInt() : texW;
					texH = geo.has("textureheight") ? geo.get("textureheight").getAsInt() : texH;
					break;
				}
			}
		}
		if (geo == null || !geo.has("bones")) {
			return null;
		}

		Map<String, Bone> byName = new LinkedHashMap<>();
		for (JsonElement be : geo.getAsJsonArray("bones")) {
			JsonObject bo = be.getAsJsonObject();
			Bone b = new Bone();
			b.name = bo.get("name").getAsString();
			b.parent = bo.has("parent") && !bo.get("parent").isJsonNull() ? bo.get("parent").getAsString() : null;
			b.pivot = vec(bo.get("pivot"));
			b.rot = vec(bo.get("rotation"));
			b.cubes = bo.has("cubes") && bo.get("cubes").isJsonArray() ? bo.getAsJsonArray("cubes") : new JsonArray();
			b.mirror = bo.has("mirror") && bo.get("mirror").getAsBoolean();
			byName.put(b.name, b);
		}

		MeshDefinition mesh = new MeshDefinition();
		Map<String, PartDefinition> defs = new LinkedHashMap<>();
		boolean progress = true;
		while (defs.size() < byName.size() && progress) {
			progress = false;
			for (Bone b : byName.values()) {
				if (defs.containsKey(b.name)) {
					continue;
				}
				Bone parent = b.parent == null ? null : byName.get(b.parent);
				PartDefinition parentDef = parent == null ? mesh.getRoot() : defs.get(parent.name);
				if (parentDef == null) {
					continue;
				}
				float px = b.pivot[0] * POS_X;
				float py = 24.0F + b.pivot[1] * POS_Y;
				float pz = b.pivot[2] * POS_Z;
				float ox = 0;
				float oy = 0;
				float oz = 0;
				if (parent != null) {
					ox = parent.pivot[0] * POS_X;
					oy = 24.0F + parent.pivot[1] * POS_Y;
					oz = parent.pivot[2] * POS_Z;
				}
				PartPose pose = PartPose.offsetAndRotation(px - ox, py - oy, pz - oz,
						b.rot[0] * ROT_X * RAD, b.rot[1] * ROT_Y * RAD, b.rot[2] * ROT_Z * RAD);

				CubeListBuilder plain = CubeListBuilder.create();
				List<Object[]> rotated = new ArrayList<>();
				for (JsonElement ce : b.cubes) {
					JsonObject c = ce.getAsJsonObject();
					float[] origin = vec(c.get("origin"));
					float[] size = vec(c.get("size"));
					float inflate = c.has("inflate") ? c.get("inflate").getAsFloat() : 0.0F;
					boolean mirror = c.has("mirror") ? c.get("mirror").getAsBoolean() : b.mirror;
					int[] uv = boxUv(c.get("uv"), size);
					float[] crot = vec(c.get("rotation"));
					boolean cubeRotated = crot[0] != 0 || crot[1] != 0 || crot[2] != 0;
					float w = size[0];
					float h = size[1];
					float d = size[2];
					float bx = b.pivot[0];
					float by = b.pivot[1];
					float bz = b.pivot[2];
					if (cubeRotated) {
						float[] cp = c.has("pivot") ? vec(c.get("pivot")) : new float[] {bx, by, bz};
						CubeListBuilder one = CubeListBuilder.create().texOffs(uv[0], uv[1]).mirror(mirror)
								.addBox(lo(origin[0], w, POS_X, cp[0]), lo(origin[1], h, POS_Y, cp[1]), lo(origin[2], d, POS_Z, cp[2]),
										w, h, d, new CubeDeformation(inflate));
						rotated.add(new Object[] {one, PartPose.offsetAndRotation((cp[0] - bx) * POS_X, (cp[1] - by) * POS_Y, (cp[2] - bz) * POS_Z,
								crot[0] * ROT_X * RAD, crot[1] * ROT_Y * RAD, crot[2] * ROT_Z * RAD)});
					} else {
						plain.texOffs(uv[0], uv[1]).mirror(mirror)
								.addBox(lo(origin[0], w, POS_X, bx), lo(origin[1], h, POS_Y, by), lo(origin[2], d, POS_Z, bz),
										w, h, d, new CubeDeformation(inflate));
					}
				}
				PartDefinition def = parentDef.addOrReplaceChild(b.name, plain, pose);
				int i = 0;
				for (Object[] r : rotated) {
					def.addOrReplaceChild(b.name + "#c" + (i++), (CubeListBuilder) r[0], (PartPose) r[1]);
				}
				defs.put(b.name, def);
				progress = true;
			}
		}

		ModelPart root = LayerDefinition.create(mesh, texW, texH).bakeRoot();
		Map<String, ModelPart> bones = new LinkedHashMap<>();
		for (Bone b : byName.values()) {
			List<String> path = new ArrayList<>();
			Bone cur = b;
			int guard = 0;
			while (cur != null && guard++ < 64) {
				path.add(0, cur.name);
				cur = cur.parent == null ? null : byName.get(cur.parent);
			}
			ModelPart p = root;
			boolean ok = true;
			for (String n : path) {
				if (!p.hasChild(n)) {
					ok = false;
					break;
				}
				p = p.getChild(n);
			}
			if (ok) {
				bones.put(b.name, p);
			}
		}
		return new GeoModel(root, bones);
	}

	private static float lo(float origin, float size, float sign, float pivot) {
		return Math.min((origin - pivot) * sign, (origin + size - pivot) * sign);
	}

	private static int[] boxUv(JsonElement uv, float[] size) {
		if (uv == null || uv.isJsonNull()) {
			return new int[] {0, 0};
		}
		if (uv.isJsonArray()) {
			JsonArray a = uv.getAsJsonArray();
			return new int[] {Math.round(a.get(0).getAsFloat()), Math.round(a.get(1).getAsFloat())};
		}

		JsonObject o = uv.getAsJsonObject();
		if (o.has("north") && o.getAsJsonObject("north").has("uv")) {
			JsonArray a = o.getAsJsonObject("north").getAsJsonArray("uv");
			return new int[] {Math.round(a.get(0).getAsFloat() - size[2]), Math.round(a.get(1).getAsFloat() - size[2])};
		}
		return new int[] {0, 0};
	}

	private static float[] vec(JsonElement e) {
		float[] v = {0, 0, 0};
		if (e != null && e.isJsonArray()) {
			JsonArray a = e.getAsJsonArray();
			for (int i = 0; i < 3 && i < a.size(); i++) {
				v[i] = a.get(i).getAsFloat();
			}
		}
		return v;
	}

	public void reset() {
		for (ModelPart p : bones.values()) {
			p.resetPose();
		}
	}

	public void apply(GeoAnim anim, double seconds, Molang.Ctx ctx) {
		if (anim == null) {
			return;
		}
		for (String name : anim.boneNames()) {
			ModelPart p = bones.get(name);
			if (p == null) {
				continue;
			}
			float[] s = anim.sample(name, seconds, ctx);
			if (s == null) {
				continue;
			}
			p.xRot += s[0] * ROT_X * RAD;
			p.yRot += s[1] * ROT_Y * RAD;
			p.zRot += s[2] * ROT_Z * RAD;
			p.x += s[3] * POS_X;
			p.y += s[4] * POS_Y;
			p.z += s[5] * POS_Z;
		}
	}
}
