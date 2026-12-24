package com.embeddtk.listcheck;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.DecodeHintType;
import com.journeyapps.barcodescanner.BarcodeView;
import com.journeyapps.barcodescanner.CameraPreview;
import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.journeyapps.barcodescanner.DefaultDecoderFactory;
import com.journeyapps.barcodescanner.Size;
import com.journeyapps.barcodescanner.camera.CameraSettings;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DpadCaptureActivity extends CaptureActivity {
    private DecoratedBarcodeView scanner;
    private boolean light;
    private String zoomText = "Starting camera";

    @Override protected DecoratedBarcodeView initializeContent() {
        scanner = super.initializeContent();
        return scanner;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        // CaptureManager initializes from the intent during super.onCreate().
        // Apply our settings afterwards, before onResume opens the camera.
        CameraSettings settings = scanner.getCameraSettings();
        settings.setContinuousFocusEnabled(true);
        settings.setMeteringEnabled(true);
        scanner.setCameraSettings(settings);

        BarcodeView preview = scanner.getBarcodeView();
        preview.setPreviewScalingStrategy(new QualityPreviewStrategy());
        DisplayMetrics screen = getResources().getDisplayMetrics();
        preview.setFramingRectSize(new Size((int)(screen.widthPixels * 0.95f),
            (int)(screen.heightPixels * 0.45f)));
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        scanner.setDecoderFactory(new DefaultDecoderFactory(Arrays.asList(
            BarcodeFormat.UPC_A, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8), hints, null, 0));

        scanner.getStatusView().setTextSize(11);
        scanner.getStatusView().setMaxLines(4);
        scanner.setTorchListener(new DecoratedBarcodeView.TorchListener() {
            @Override public void onTorchOn() { light = true; updateStatus(); }
            @Override public void onTorchOff() { light = false; updateStatus(); }
        });
        preview.addStateListener(new CameraPreview.StateListener() {
            @Override public void previewSized() { }
            @Override public void previewStarted() { changeZoom(0); }
            @Override public void previewStopped() { }
            @Override public void cameraError(Exception error) { }
            @Override public void cameraClosed() { }
        });
        updateStatus();
    }

    private void updateStatus() {
        if (isFinishing() || isDestroyed()) return;
        scanner.setStatusText(zoomText + " | Left/Right zoom\nOK: light "
            + (light ? "on" : "off") + " | Back: cancel");
    }

    private void changeZoom(int direction) {
        if (!scanner.getBarcodeView().isPreviewActive()) return;
        scanner.changeCameraParameters(parameters -> {
            List<Integer> ratios = parameters.getZoomRatios();
            if (!parameters.isZoomSupported() || ratios == null || ratios.isEmpty()) {
                runOnUiThread(() -> { zoomText = "Zoom unavailable"; updateStatus(); });
                return parameters;
            }
            int index = ScannerTuning.nextZoomIndex(ratios, parameters.getZoom(), direction);
            if (direction != 0) parameters.setZoom(index);
            String label = String.format(Locale.US, "%.2fx", ratios.get(index) / 100.0);
            runOnUiThread(() -> { zoomText = label; updateStatus(); });
            return parameters;
        });
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (event.getRepeatCount() == 0 || event.getRepeatCount() % 3 == 0)
                changeZoom(code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() == 0 && scanner != null) {
                if (getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                    if (light) scanner.setTorchOff(); else scanner.setTorchOn();
                } else scanner.setStatusText(zoomText + " | Left/Right zoom\nNo camera light | Back: cancel");
            }
            return true;
        }
        return super.onKeyDown(code, event);
    }

    @Override public boolean onKeyUp(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT
            || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) return true;
        return super.onKeyUp(code, event);
    }
}
