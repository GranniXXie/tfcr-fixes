package org.tfcr.timepage;

/** Hand-cut 7 by 11 marks. Each set bit is a chisel cell, most significant bit on the left. */
final class Cinders {
    static final int[][] MARKS = {
        {0x1e,0x33,0x63,0x63,0x63,0x63,0x63,0x63,0x63,0x66,0x3c},
        {0x06,0x0e,0x1e,0x36,0x06,0x06,0x06,0x06,0x06,0x0e,0x1f},
        {0x3e,0x63,0x43,0x03,0x06,0x0c,0x18,0x30,0x60,0x63,0x7e},
        {0x7e,0x03,0x06,0x0c,0x1e,0x03,0x03,0x03,0x43,0x66,0x3c},
        {0x06,0x0e,0x1e,0x36,0x66,0x66,0x7f,0x06,0x06,0x06,0x0e},
        {0x3f,0x60,0x60,0x60,0x7e,0x03,0x03,0x03,0x43,0x66,0x3c},
        {0x0e,0x18,0x30,0x60,0x7e,0x63,0x63,0x63,0x63,0x66,0x3c},
        {0x7e,0x63,0x03,0x06,0x0c,0x0c,0x18,0x18,0x30,0x30,0x60},
        {0x1e,0x33,0x63,0x63,0x36,0x1c,0x36,0x63,0x63,0x66,0x3c},
        {0x1e,0x33,0x63,0x63,0x63,0x63,0x3f,0x03,0x06,0x0c,0x38}
    };
    private static final int[] HEAT = {
        0xfffff5bd,0xffffe09c,0xffffcc78,0xffffb75e,0xffffa048,0xffff9138,
        0xffff8028,0xfff66924,0xffed551f,0xffde401c,0xffc73016
    };

    @FunctionalInterface
    interface Ink {
        void fill(int x1, int y1, int x2, int y2, int color);
    }

    static void draw(Ink ink, int center, int top, int days) {
        String value = Integer.toString(days);
        int start = center - (value.length() * 17 - 3) / 2;
        // Cold steel bevel, scorched recess, then a hot broken edge.
        for (int pass = 0; pass < 3; pass++) {
            for (int i = 0; i < value.length(); i++) {
                int[] mark = MARKS[value.charAt(i) - '0'];
                for (int row = 0; row < mark.length; row++) {
                    int bits = mark[row];
                    while (bits != 0) {
                        int right = Integer.numberOfTrailingZeros(bits);
                        int length = Integer.numberOfTrailingZeros(~(bits >>> right));
                        bits &= ~(((1 << length) - 1) << right);
                        int x = start + i * 17 + 2 * (7 - right - length);
                        int y = top + 2 * row;
                        int end = x + 2 * length;
                        switch (pass) {
                            case 0 -> ink.fill(x - 1, y, end + 1, y + 4, 0xff966240);
                            case 1 -> ink.fill(x - 1, y - 1, end + 1, y + 3, 0xff240e0a);
                            case 2 -> {
                                ink.fill(x, y, end, y + 2, HEAT[row]);
                                if ((row + i * 3) % 5 == 2) ink.fill(x, y, x + 1, y + 1, 0xff79331f);
                            }
                        }
                    }
                }
            }
        }
    }
}
