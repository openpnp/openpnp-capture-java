package org.openpnp.capture;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;

import java.awt.image.BufferedImage;

import org.junit.Test;
import org.openpnp.capture.library.CapFormatInfo;
import org.openpnp.capture.library.OpenpnpCaptureLibrary;

import com.sun.jna.Memory;

public class CaptureStreamTest {
    private static class TestStream extends CaptureStream {
        byte[] frame = {(byte) 255, 34, 17, 0, 51, (byte) 187};
        int result = OpenpnpCaptureLibrary.CAPRESULT_OK;
        int calls;

        TestStream() {
            super(null, 0, new CaptureFormat(0, new CapFormatInfo(2, 1, 0, 30, 24)));
        }

        @Override
        int captureFrame(Memory buffer) {
            calls++;
            buffer.write(0, frame, 0, frame.length);
            return result;
        }
    }

    @Test
    public void captureBytesReturnsIndependentRgbFrames() throws Exception {
        TestStream stream = new TestStream();
        byte[] first = stream.captureBytes();
        assertArrayEquals(stream.frame, first);

        stream.frame[0] = 42;
        byte[] second = stream.captureBytes();
        assertNotSame(first, second);
        assertArrayEquals(stream.frame, second);
        assertEquals(255, first[0] & 0xff);
        assertEquals(2, stream.calls);
    }

    @Test
    public void capturePreservesPixelColors() throws Exception {
        TestStream stream = new TestStream();
        BufferedImage image = stream.capture();
        assertEquals(1, stream.calls);
        assertEquals(BufferedImage.TYPE_3BYTE_BGR, image.getType());
        assertEquals(0xffff2211, image.getRGB(0, 0));
        assertEquals(0xff0033bb, image.getRGB(1, 0));
    }

    @Test
    public void bothMethodsReportCaptureErrors() {
        TestStream stream = new TestStream();
        stream.result = OpenpnpCaptureLibrary.CAPRESULT_ERR;
        CaptureException bytesError = assertThrows(CaptureException.class, stream::captureBytes);
        assertEquals(stream.result, bytesError.getResult());
        CaptureException imageError = assertThrows(CaptureException.class, stream::capture);
        assertEquals(stream.result, imageError.getResult());
    }
}
