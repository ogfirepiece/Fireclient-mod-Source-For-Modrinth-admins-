package com.fireclient.mod.client.media;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;


public final class MediaImages {
	private MediaImages() {
	}

	public static BufferedImage rgb(int[] argb, int w, int h) {
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		img.setRGB(0, 0, w, h, argb, 0, w);
		return img;
	}

	public static byte[] jpeg(int[] argb, int w, int h, float quality) throws IOException {
		return jpeg(rgb(argb, w, h), quality);
	}

	public static byte[] jpeg(BufferedImage rgb, float quality) throws IOException {
		BufferedImage src = rgb;
		if (src.getType() != BufferedImage.TYPE_INT_RGB) {
			src = new BufferedImage(rgb.getWidth(), rgb.getHeight(), BufferedImage.TYPE_INT_RGB);
			for (int y = 0; y < rgb.getHeight(); y++) {
				for (int x = 0; x < rgb.getWidth(); x++) {
					src.setRGB(x, y, rgb.getRGB(x, y));
				}
			}
		}
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
		ImageWriteParam param = writer.getDefaultWriteParam();
		param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
		param.setCompressionQuality(quality);
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ImageOutputStream ios = ImageIO.createImageOutputStream(bos)) {
			writer.setOutput(ios);
			writer.write(null, new IIOImage(src, null, null), param);
		} finally {
			writer.dispose();
		}
		return bos.toByteArray();
	}

	public static byte[] png(BufferedImage img) throws IOException {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		ImageIO.write(img, "png", bos);
		return bos.toByteArray();
	}


	public static byte[] jpegToPng(byte[] jpeg) throws IOException {
		BufferedImage img = ImageIO.read(new ByteArrayInputStream(jpeg));
		if (img == null) {
			throw new IOException("not an image");
		}
		return png(img);
	}


	public static BufferedImage scaleToWidth(BufferedImage src, int targetW) {
		if (src.getWidth() <= targetW) {
			return src;
		}
		int targetH = Math.max(1, Math.round(src.getHeight() * (targetW / (float) src.getWidth())));
		int[] out = new int[targetW * targetH];
		float sx = src.getWidth() / (float) targetW;
		float sy = src.getHeight() / (float) targetH;
		for (int y = 0; y < targetH; y++) {
			int y0 = Math.min(src.getHeight() - 1, (int) (y * sy));
			int y1 = Math.min(src.getHeight() - 1, (int) ((y + 1) * sy - 0.001F));
			for (int x = 0; x < targetW; x++) {
				int x0 = Math.min(src.getWidth() - 1, (int) (x * sx));
				int x1 = Math.min(src.getWidth() - 1, (int) ((x + 1) * sx - 0.001F));
				int a = src.getRGB(x0, y0);
				int b = src.getRGB(x1, y0);
				int c = src.getRGB(x0, y1);
				int d = src.getRGB(x1, y1);
				int r = (((a >> 16) & 255) + ((b >> 16) & 255) + ((c >> 16) & 255) + ((d >> 16) & 255)) >> 2;
				int g = (((a >> 8) & 255) + ((b >> 8) & 255) + ((c >> 8) & 255) + ((d >> 8) & 255)) >> 2;
				int bl = ((a & 255) + (b & 255) + (c & 255) + (d & 255)) >> 2;
				out[y * targetW + x] = 0xFF000000 | (r << 16) | (g << 8) | bl;
			}
		}
		return rgb(out, targetW, targetH);
	}

	public static byte[] thumbnail(byte[] jpegOrPng, int width) throws IOException {
		BufferedImage img = ImageIO.read(new ByteArrayInputStream(jpegOrPng));
		if (img == null) {
			throw new IOException("not an image");
		}
		return jpeg(scaleToWidth(img, width), 0.7F);
	}
}
