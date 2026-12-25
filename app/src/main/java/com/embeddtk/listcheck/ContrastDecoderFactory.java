package com.embeddtk.listcheck;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.Binarizer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.common.BitArray;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.journeyapps.barcodescanner.Decoder;
import com.journeyapps.barcodescanner.DecoderFactory;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

final class ContrastDecoderFactory implements DecoderFactory {
    static final int NORMAL = 0, AUTO = 1, BLACK_WHITE = 2;
    private final AtomicInteger mode;
    ContrastDecoderFactory(AtomicInteger mode) { this.mode = mode; }

    @Override public Decoder createDecoder(Map<DecodeHintType, ?> baseHints) {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.putAll(baseHints);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(
            BarcodeFormat.UPC_A, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8));
        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(hints);
        return new ContrastDecoder(reader, mode);
    }

    private static final class ContrastDecoder extends Decoder {
        private final AtomicInteger mode;
        private String pending;
        private long pendingAt;
        private int frame, previousMode = -1;
        ContrastDecoder(MultiFormatReader reader, AtomicInteger mode) {
            super(reader);
            this.mode = mode;
        }

        @Override public Result decode(LuminanceSource source) {
            int selected = mode.get();
            if (selected != previousMode) {
                pending = null; frame = 0; previousMode = selected;
            }
            // Keep the existing grayscale decoder as the first attempt.
            Result result = super.decode(source);
            if (result != null) { pending = null; return result; }
            if (selected == NORMAL) return null;
            try {
                LuminanceSource enhanced = new ContrastLuminanceSource(source);
                if (selected == AUTO) result = super.decode(enhanced);
                if (result == null && (selected == BLACK_WHITE || ++frame % 2 == 0)) {
                    result = decode(new BinaryBitmap(new AdaptiveRowBinarizer(enhanced)));
                }
                if (result == null) return null;
                // Require two matching enhanced reads within two seconds.
                String identity = result.getBarcodeFormat() + ":" + result.getText();
                long now = System.nanoTime();
                if (identity.equals(pending) && now - pendingAt < 2000000000L) {
                    pending = null;
                    return result;
                }
                pending = identity; pendingAt = now;
                return null;
            } catch (RuntimeException error) {
                return null; // A troublesome frame must not stop the camera.
            }
        }
    }

    /** Local black/white threshold, useful with shadows across a barcode. */
    private static final class AdaptiveRowBinarizer extends GlobalHistogramBinarizer {
        AdaptiveRowBinarizer(LuminanceSource source) { super(source); }

        @Override public BitArray getBlackRow(int y, BitArray row) throws NotFoundException {
            int width = getWidth();
            if (row == null || row.getSize() < width) row = new BitArray(width);
            else row.clear();
            byte[] pixels = getLuminanceSource().getRow(y, null);
            int[] sum = new int[width + 1];
            for (int x = 0; x < width; x++) sum[x + 1] = sum[x] + (pixels[x] & 255);
            int radius = Math.max(8, width / 16);
            for (int x = 0; x < width; x++) {
                int left = Math.max(0, x - radius), right = Math.min(width, x + radius + 1);
                int threshold = (sum[right] - sum[left]) / (right - left) - 4;
                if ((pixels[x] & 255) < threshold) row.set(x);
            }
            return row;
        }

        @Override public Binarizer createBinarizer(LuminanceSource source) {
            return new AdaptiveRowBinarizer(source);
        }
    }
}
