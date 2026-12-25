package com.embeddtk.listcheck;

import com.google.zxing.LuminanceSource;

/** Row-wise percentile stretch: camera pixels only, with no generated detail. */
final class ContrastLuminanceSource extends LuminanceSource {
    private final LuminanceSource source;
    ContrastLuminanceSource(LuminanceSource source) {
        super(source.getWidth(), source.getHeight());
        this.source = source;
    }

    @Override public byte[] getRow(int y, byte[] row) {
        int width = getWidth();
        byte[] raw = source.getRow(y, null);
        if (row == null || row.length < width) row = new byte[width];
        int[] histogram = new int[256];
        for (int x = 0; x < width; x++) histogram[raw[x] & 255]++;
        int clip = Math.max(1, width / 100);
        int low = 0, high = 255, count = 0;
        while (low < 255 && count + histogram[low] < clip) count += histogram[low++];
        count = 0;
        while (high > low && count + histogram[high] < clip) count += histogram[high--];
        int range = high - low;
        if (range < 4) {
            System.arraycopy(raw, 0, row, 0, width);
            return row;
        }
        for (int x = 0; x < width; x++) {
            int value = ((raw[x] & 255) - low) * 255 / range;
            row[x] = (byte)Math.max(0, Math.min(255, value));
        }
        return row;
    }

    @Override public byte[] getMatrix() {
        int width = getWidth(), height = getHeight();
        byte[] matrix = new byte[width * height], row = null;
        for (int y = 0; y < height; y++) {
            row = getRow(y, row);
            System.arraycopy(row, 0, matrix, y * width, width);
        }
        return matrix;
    }
}
