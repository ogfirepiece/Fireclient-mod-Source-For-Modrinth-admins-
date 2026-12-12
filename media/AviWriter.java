package com.fireclient.mod.client.media;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;


public final class AviWriter implements AutoCloseable {
	private final RandomAccessFile file;
	private final int width;
	private final int height;
	private final int fps;
	private final int maxFrames;
	private final List<int[]> index = new ArrayList<>();
	private long moviStart;
	private long moviSizePos;
	private long riffSizePos;
	private long avihTotalPos;
	private long strhLengthPos;
	private int lastIndex = -1;
	private int maxChunk;
	private boolean closed;

	public AviWriter(Path path, int width, int height, int fps, int maxFrames) throws IOException {
		this.file = new RandomAccessFile(path.toFile(), "rw");
		this.file.setLength(0);
		this.width = width;
		this.height = height;
		this.fps = fps;
		this.maxFrames = maxFrames;
		writeHeader();
	}

	private static byte[] le32(int v) {
		return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array();
	}

	private void fourcc(String s) throws IOException {
		file.write(s.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
	}

	private void u32(int v) throws IOException {
		file.write(le32(v));
	}

	private void u16(int v) throws IOException {
		file.write(new byte[] {(byte) v, (byte) (v >> 8)});
	}

	private void writeHeader() throws IOException {
		fourcc("RIFF");
		riffSizePos = file.getFilePointer();
		u32(0);
		fourcc("AVI ");

		fourcc("LIST");
		u32(4 + 8 + 56 + 12 + 8 + 56 + 8 + 40);
		fourcc("hdrl");
		fourcc("avih");
		u32(56);
		u32(1_000_000 / fps);
		u32(0);
		u32(0);
		u32(0x10);
		avihTotalPos = file.getFilePointer();
		u32(0);
		u32(0);
		u32(1);
		u32(0);
		u32(width);
		u32(height);
		for (int i = 0; i < 4; i++) {
			u32(0);
		}

		fourcc("LIST");
		u32(4 + 8 + 56 + 8 + 40);
		fourcc("strl");
		fourcc("strh");
		u32(56);
		fourcc("vids");
		fourcc("MJPG");
		u32(0);
		u16(0);
		u16(0);
		u32(0);
		u32(1);
		u32(fps);
		u32(0);
		strhLengthPos = file.getFilePointer();
		u32(0);
		u32(0);
		u32(-1);
		u32(0);
		u16(0);
		u16(0);
		u16(width);
		u16(height);
		fourcc("strf");
		u32(40);
		u32(40);
		u32(width);
		u32(height);
		u16(1);
		u16(24);
		fourcc("MJPG");
		u32(width * height * 3);
		u32(0);
		u32(0);
		u32(0);
		u32(0);

		fourcc("LIST");
		moviSizePos = file.getFilePointer();
		u32(0);
		fourcc("movi");
		moviStart = file.getFilePointer() - 4;
	}


	public synchronized boolean addFrame(long timeMs, byte[] jpeg) throws IOException {
		if (closed) {
			return false;
		}
		int slot = (int) Math.round(timeMs * fps / 1000.0);
		if (slot <= lastIndex || slot >= maxFrames) {
			return false;
		}
		for (int gap = lastIndex + 1; gap < slot; gap++) {
			if (lastIndex >= 0) {
				chunk(new byte[0]);
			} else {
				chunk(jpeg);
			}
			lastIndex++;
		}
		chunk(jpeg);
		lastIndex = slot;
		return true;
	}

	private void chunk(byte[] data) throws IOException {
		long pos = file.getFilePointer();
		fourcc("00dc");
		u32(data.length);
		file.write(data);
		if ((data.length & 1) != 0) {
			file.write(0);
		}
		index.add(new int[] {(int) (pos - moviStart), data.length});
		maxChunk = Math.max(maxChunk, data.length);
	}

	public synchronized int frames() {
		return index.size();
	}

	public synchronized int durationMs() {
		return (int) (index.size() * 1000L / fps);
	}

	@Override
	public synchronized void close() throws IOException {
		if (closed) {
			return;
		}
		closed = true;
		long moviEnd = file.getFilePointer();
		fourcc("idx1");
		u32(index.size() * 16);
		for (int[] e : index) {
			fourcc("00dc");
			u32(e[1] == 0 ? 0 : 0x10);
			u32(e[0]);
			u32(e[1]);
		}
		long end = file.getFilePointer();
		file.seek(riffSizePos);
		u32((int) (end - 8));
		file.seek(moviSizePos);
		u32((int) (moviEnd - moviSizePos - 4));
		file.seek(avihTotalPos);
		u32(index.size());
		file.seek(strhLengthPos);
		u32(index.size());
		file.close();
	}
}
