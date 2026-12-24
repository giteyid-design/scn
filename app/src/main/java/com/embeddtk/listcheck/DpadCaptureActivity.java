package com.embeddtk.listcheck;

import android.content.pm.PackageManager;
import android.view.KeyEvent;
import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

public class DpadCaptureActivity extends CaptureActivity {
    private DecoratedBarcodeView scanner;
    private boolean light;
    @Override protected DecoratedBarcodeView initializeContent() {
        scanner = super.initializeContent();
        return scanner;
    }
    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() == 0 && scanner != null && getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                light = !light;
                if (light) scanner.setTorchOn(); else scanner.setTorchOff();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
