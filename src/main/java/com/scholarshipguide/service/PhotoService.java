package com.scholarshipguide.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.stereotype.Service;

@Service
public class PhotoService {

    private static final long MAX_PIXELS = 25_000_000L;
    private static final int MIN_SIDE = 60;
    private static final double SHRINK = 0.85;

    public record Result(byte[] bytes, int width, int height, int quality) {
    }

    public Result resize(byte[] input, int maxKb, Integer width, Integer height) throws IOException {
        BufferedImage base = toRgb(read(input));
        boolean fixed = width != null && height != null;
        if (fixed) {
            base = coverCrop(base, width, height);
        }
        long maxBytes = maxKb * 1024L;
        BufferedImage candidate = base;
        while (true) {
            Result result = fit(candidate, maxBytes);
            if (result != null) {
                return result;
            }
            if (fixed) {
                throw new PhotoException("Cannot reach " + maxKb + " KB at " + width + " x " + height
                        + ". Choose a larger size or smaller dimensions.");
            }
            int nextWidth = (int) Math.round(candidate.getWidth() * SHRINK);
            int nextHeight = (int) Math.round(candidate.getHeight() * SHRINK);
            if (nextWidth < MIN_SIDE || nextHeight < MIN_SIDE) {
                throw new PhotoException("This photo cannot be reduced to " + maxKb + " KB. Choose a larger size.");
            }
            candidate = scale(candidate, nextWidth, nextHeight);
        }
    }

    private BufferedImage read(byte[] bytes) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) {
                throw new PhotoException("That file is not a supported image. Use JPG, PNG, GIF or BMP.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > MAX_PIXELS) {
                    throw new PhotoException("That image is too large. Use a photo under 25 megapixels.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private BufferedImage toRgb(BufferedImage source) {
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            g.drawImage(source, 0, 0, null);
        } finally {
            g.dispose();
        }
        return rgb;
    }

    private BufferedImage coverCrop(BufferedImage source, int targetWidth, int targetHeight) {
        double ratio = Math.max(targetWidth / (double) source.getWidth(), targetHeight / (double) source.getHeight());
        int scaledWidth = (int) Math.round(source.getWidth() * ratio);
        int scaledHeight = (int) Math.round(source.getHeight() * ratio);
        BufferedImage out = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            applyQuality(g);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, targetWidth, targetHeight);
            g.drawImage(source, (targetWidth - scaledWidth) / 2, (targetHeight - scaledHeight) / 2,
                    scaledWidth, scaledHeight, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private BufferedImage scale(BufferedImage source, int width, int height) {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            applyQuality(g);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private void applyQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private Result fit(BufferedImage image, long maxBytes) throws IOException {
        int low = 5;
        int high = 95;
        byte[] best = encode(image, low / 100f);
        if (best.length > maxBytes) {
            return null;
        }
        int bestQuality = low;
        while (low < high) {
            int mid = (low + high + 1) / 2;
            byte[] data = encode(image, mid / 100f);
            if (data.length <= maxBytes) {
                best = data;
                bestQuality = mid;
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return new Result(best, image.getWidth(), image.getHeight(), bestQuality);
    }

    private byte[] encode(BufferedImage image, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }
}
