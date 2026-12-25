package com.embeddtk.listcheck;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.Decoder;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class ContrastDecoderTest {
    private static final String UPC = "732973000939";
    private Decoder decoder(int mode) {
        return new ContrastDecoderFactory(new AtomicInteger(mode)).createDecoder(Collections.emptyMap());
    }
    private PlanarYUVLuminanceSource fixture(int dark, int light, boolean shadow) throws Exception {
        int width = 300, height = 80;
        BitMatrix barcode = new MultiFormatWriter().encode(UPC, BarcodeFormat.UPC_A, width, height);
        byte[] pixels = new byte[width * height];
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int value = barcode.get(x,y) ? dark : light;
            if (shadow) value += x / 5;
            pixels[y * width + x] = (byte)value;
        }
        return new PlanarYUVLuminanceSource(pixels,width,height,0,0,width,height,false);
    }
    @Test public void regularBarcodeStillReadsImmediately() throws Exception {
        Result result = decoder(ContrastDecoderFactory.AUTO).decode(fixture(0,255,false));
        assertNotNull(result);
        assertEquals(UPC,result.getText());
    }
    @Test public void contrastRecoversBarcodeThatNormalModeCannotRead() throws Exception {
        PlanarYUVLuminanceSource image = fixture(121,126,false);
        assertNull(decoder(ContrastDecoderFactory.NORMAL).decode(image));
        Decoder enhanced = decoder(ContrastDecoderFactory.AUTO);
        assertNull(enhanced.decode(image)); // First enhanced read is not yet confirmed.
        Result result = enhanced.decode(image);
        assertNotNull(result);
        assertEquals(UPC,result.getText());
    }
    @Test public void localBlackWhiteThresholdReadsAcrossUnevenLighting() throws Exception {
        PlanarYUVLuminanceSource image = fixture(85,100,true);
        Decoder enhanced = decoder(ContrastDecoderFactory.BLACK_WHITE);
        Result result = null;
        for (int i = 0; i < 4 && result == null; i++) result = enhanced.decode(image);
        assertNotNull(result);
        assertEquals(UPC,result.getText());
    }
    @Test public void blankFrameDoesNotInventBarcode() {
        byte[] data = new byte[300*80];
        java.util.Arrays.fill(data,(byte)125);
        PlanarYUVLuminanceSource image = new PlanarYUVLuminanceSource(data,300,80,0,0,300,80,false);
        for (int mode = 0; mode < 3; mode++) {
            Decoder enhanced = decoder(mode);
            for (int i = 0; i < 3; i++) assertNull(enhanced.decode(image));
        }
    }
    @Test public void processingLeavesCameraPixelsUnchanged() {
        byte[] data = {(byte)121,(byte)126,(byte)121,(byte)126};
        byte[] original = data.clone();
        PlanarYUVLuminanceSource image = new PlanarYUVLuminanceSource(data,4,1,0,0,4,1,false);
        byte[] enhanced = new ContrastLuminanceSource(image).getRow(0,null);
        assertArrayEquals(original,data);
        assertEquals(0,enhanced[0] & 255);
        assertEquals(255,enhanced[1] & 255);
    }
}
