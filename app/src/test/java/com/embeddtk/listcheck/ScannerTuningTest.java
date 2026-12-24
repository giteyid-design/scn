package com.embeddtk.listcheck;

import com.journeyapps.barcodescanner.Size;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class ScannerTuningTest {
    @Test public void smallScreenStillUsesDetailedPreview() {
        Size chosen = ScannerTuning.choosePreview(Arrays.asList(new Size(320,240),
            new Size(1920,1080), new Size(1280,720), new Size(640,480)));
        assertEquals(1280, chosen.width);
        assertEquals(720, chosen.height);
    }
    @Test public void lowResolutionCameraUsesItsBestAvailableSize() {
        Size chosen = ScannerTuning.choosePreview(Arrays.asList(new Size(320,240), new Size(640,480)));
        assertEquals(640, chosen.width);
        assertEquals(480, chosen.height);
    }
    @Test public void onlyLargeCameraModesStillHaveFallback() {
        Size chosen = ScannerTuning.choosePreview(Arrays.asList(new Size(3840,2160), new Size(1920,1080)));
        assertEquals(1920, chosen.width);
    }
    @Test public void portraitPreviewSizesAreSupported() {
        Size chosen = ScannerTuning.choosePreview(Arrays.asList(new Size(480,640), new Size(960,1280)));
        assertEquals(1280, chosen.height);
    }
    @Test public void zoomUsesActualRatiosAndStopsAtThreeTimes() {
        assertEquals(1, ScannerTuning.nextZoomIndex(Arrays.asList(100,125,150,200,300,400),0,1));
        assertEquals(4, ScannerTuning.nextZoomIndex(Arrays.asList(100,125,150,200,300,400),4,1));
        assertEquals(0, ScannerTuning.nextZoomIndex(Arrays.asList(100,125,150),0,-1));
        assertEquals(0, ScannerTuning.nextZoomIndex(Arrays.asList(100,200,300),1,-1));
    }
    @Test public void unavailableOrSingleZoomModeIsSafe() {
        assertEquals(0, ScannerTuning.nextZoomIndex(Collections.emptyList(),0,1));
        assertEquals(0, ScannerTuning.nextZoomIndex(Collections.singletonList(100),0,1));
        assertEquals(0, ScannerTuning.nextZoomIndex(null,0,1));
    }
}
