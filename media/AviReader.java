package com.fireclient.mod.client.media;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;


public final class AviReader {
	public final int width;
	public final int height;
	public final int fps;
	private final List<int[]> frames;
	private final byte[] data;

	private AviReader(byte[] data, int width, int height, int fps, List<int[]> frames) {
		this.data = data;
		this.width = width;
		this.height = height;
		this.fps = fps;
		this.frames = frames;
	}

	public int frameCount() {
		return frames.size();
	}

	public int durationMs() {
		return (int) (frames.size() * 1000L / Math.max(1, fps));
	}


	public byte[] jpegAt(int slot) {
		for (int i = Math.min(slot, frames.size() - 1); i >= 0; i--) {
			int[] f = frames.get(i);
			if (f[1] > 0) {
				byte[] out = new byte[f[1]];
				System.arraycopy(data, f[0], out, 0, f[1]);
				return out;
			}
		}
		return null;
	}


	public int pictureSlot(int slot) {
		for (int i = Math.min(slot, frames.size() - 1); i >= 0; i--) {
			if (frames.get(i)[1] > 0) {
				return i;
			}
		}
		return -1;
	}

	public static AviReader parse(byte[] d) {
		if (d == null || d.length < 64 || d.length > 40_000_000) {
			return null;
		}
		ByteBuffer b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
		if (!tag(d, 0, "RIFF") || !tag(d, 8, "AVI ")) {
			return null;
		}
		int width = 0;
		int height = 0;
		int fps = 15;
		List<int[]> frames = new ArrayList<>();
		try {
			int pos = 12;
			while (pos + 8 <= d.length) {
				String id = new String(d, pos, 4, java.nio.charset.StandardCharsets.US_ASCII);
				int size = b.getInt(pos + 4);
				if (size < 0) {
					return null;
				}
				int body = pos + 8;
				if (id.equals("LIST")) {
					String type = new String(d, body, 4, java.nio.charset.StandardCharsets.US_ASCII);
					if (type.equals("hdrl")) {
						int[] info = headers(d, b, body + 4, Math.min(d.length, body + size));
						if (info == null) {
							return null;
						}
						width = info[0];
						height = info[1];
						fps = info[2];
					} else if (type.equals("movi")) {
						int p = body + 4;
						int end = Math.min(d.length, body + size);
						while (p + 8 <= end && frames.size() < 4000) {
							int csize = b.getInt(p + 4);
							if (csize < 0 || p + 8 + csize > d.length) {
								return null;
							}
							if (tag(d, p, "00dc")) {
								frames.add(new int[] {p + 8, csize});
							}
							p += 8 + csize + (csize & 1);
						}
					}
					pos = body + size + (size & 1);
				} else {
					pos = body + size + (size & 1);
				}
			}
		} catch (RuntimeException e) {
			return null;
		}
		if (width <= 0 || height <= 0 || width > 4096 || height > 4096 || fps < 1 || fps > 60 || frames.isEmpty()) {
			return null;
		}
		return new AviReader(d, width, height, fps, frames);
	}

	private static int[] headers(byte[] d, ByteBuffer b, int start, int end) {
		int width = 0;
		int height = 0;
		int fps = 0;
		int pos = start;
		while (pos + 8 <= end) {
			String id = new String(d, pos, 4, java.nio.charset.StandardCharsets.US_ASCII);
			int size = b.getInt(pos + 4);
			if (size < 0) {
				return null;
			}
			int body = pos + 8;
			if (id.equals("avih")) {
				width = b.getInt(body + 32);
				height = b.getInt(body + 36);
			} else if (id.equals("strh") && tag(d, body, "vids")) {
				int scale = b.getInt(body + 20);
				int rate = b.getInt(body + 24);
				fps = scale <= 0 ? 0 : Math.round(rate / (float) scale);
			} else if (id.equals("LIST")) {
				int[] inner = headers(d, b, body + 4, Math.min(end, body + size));
				if (inner != null && inner[2] > 0) {
					fps = inner[2];
				}
			}
			pos = body + size + (size & 1);
		}
		return new int[] {width, height, fps <= 0 ? 15 : fps};
	}

	private static boolean tag(byte[] d, int pos, String t) {
		if (pos + 4 > d.length) {
			return false;
		}
		for (int i = 0; i < 4; i++) {
			if (d[pos + i] != (byte) t.charAt(i)) {
				return false;
			}
		}
		return true;
	}
}
