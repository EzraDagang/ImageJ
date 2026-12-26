package ij.plugin.filter;

import static org.junit.Assert.*;
import ij.IJ;
import ij.ImagePlus;
import ij.process.FloatProcessor;
import java.awt.event.KeyEvent;
import org.junit.Test;

public class ConvolverTest {

	@Test
	public void escapeCancelsAndRestoresTheImage() {
		FloatProcessor ip = new FloatProcessor(1000, 1000);
		ip.setf(500, 999, 7f);
		ip.snapshot();
		Convolver convolver = new Convolver();
		convolver.setup("", new ImagePlus("test", ip));
		float[] kernel = new float[31*31];
		kernel[0] = 1f;
		IJ.setKeyDown(KeyEvent.VK_ESCAPE);
		try {
			assertFalse(convolver.convolveFloat(ip, kernel, 31, 31));
			assertEquals(7f, ip.getf(500, 999), 0f);
			assertEquals(0f, ip.getf(515, 999), 0f);
		} finally {
			IJ.resetEscape();
		}
	}
}
