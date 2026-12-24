package com.embeddtk.listcheck;

import com.journeyapps.barcodescanner.Size;
import java.util.List;

final class ScannerTuning {
    private ScannerTuning() { }

    // Decouple camera detail from the tiny display. Cap work at about 1.2 MP.
    static Size choosePreview(List<Size> supported) {
        Size best = null, smallest = null;
        for (Size size : supported) {
            if (size.width <= 0 || size.height <= 0) continue;
            long area = (long)size.width * size.height;
            if (smallest == null || area < (long)smallest.width * smallest.height) smallest = size;
            if (Math.max(size.width, size.height) <= 1280 && area <= 1280L * 960
                && (best == null || area > (long)best.width * best.height)) best = size;
        }
        if (best != null) return best;
        if (smallest != null) return smallest;
        throw new IllegalArgumentException("No supported camera preview sizes");
    }

    // Ratios are supplied by the camera, in percent and ascending order.
    // Use approximately 0.25x steps, with a 3x ceiling to limit digital blur.
    static int nextZoomIndex(List<Integer> ratios, int current, int direction) {
        if (ratios == null || ratios.isEmpty()) return 0;
        current = Math.max(0, Math.min(current, ratios.size() - 1));
        if (direction == 0) return current;
        int limit = 0;
        for (int i = 0; i < ratios.size(); i++) if (ratios.get(i) <= 300) limit = i;
        int target = Math.max(ratios.get(0), Math.min(300, ratios.get(current) + (direction > 0 ? 25 : -25)));
        int best = Math.min(current, limit), distance = Integer.MAX_VALUE;
        for (int i = 0; i <= limit; i++) {
            int d = Math.abs(ratios.get(i) - target);
            if (d < distance) { best = i; distance = d; }
        }
        if (direction > 0 && best <= current) best = Math.min(current + 1, limit);
        if (direction < 0 && best >= current) best = Math.max(current - 1, 0);
        return best;
    }
}
