package com.tfcr.tfcrfixes.client;

import java.awt.image.BufferedImage;

/** A read-only, one-row view for the method-local PNGs in FTB Chunks 2101.1.25. */
public final class FtbMapRows extends BufferedImage {
    private static final int SIZE = 512;
    private final int[] pixels = new int[SIZE];
    private int row = -1;

    private FtbMapRows(BufferedImage image) {
        super(image.getColorModel(), image.getRaster(), image.isAlphaPremultiplied(), null);
    }

    public static BufferedImage view(BufferedImage image) {
        if (image == null || image.getClass() != BufferedImage.class
                || image.getWidth() != SIZE || image.getHeight() != SIZE
                || (image.getType() != TYPE_3BYTE_BGR && image.getType() != TYPE_4BYTE_ABGR)
                || !image.getColorModel().getColorSpace().isCS_sRGB()) return image;
        return new FtbMapRows(image);
    }

    @Override
    public int getRGB(int x, int y) {
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE) return super.getRGB(x, y);
        // The original loop reads the five decoded PNGs in scanline order. In
        // particular, both height and biome read the very same ARGB integer.
        if (row != y) {
            super.getRGB(0, y, SIZE, 1, pixels, 0, SIZE);
            row = y;
        }
        return pixels[x];
    }
}
