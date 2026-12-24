package com.embeddtk.listcheck;

import com.journeyapps.barcodescanner.Size;
import com.journeyapps.barcodescanner.camera.FitCenterStrategy;
import java.util.List;

final class QualityPreviewStrategy extends FitCenterStrategy {
    @Override public Size getBestPreviewSize(List<Size> sizes, Size desired) {
        return ScannerTuning.choosePreview(sizes);
    }
}
