package ij.plugin.filter;

import static org.junit.Assert.*;
import ij.process.FloatProcessor;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class ConvolutionCalculatorTest {

	private static FloatProcessor image() {
		return new FloatProcessor(3, 3, new float[] {1,2,3, 4,5,6, 7,8,9});
	}

	private static void assertPixels(float[] expected, FloatProcessor ip) {
		assertArrayEquals(expected, (float[])ip.getPixels(), 1e-5f);
	}

	private static float[] ones(int n) {
		float[] kernel = new float[n];
		java.util.Arrays.fill(kernel, 1f);
		return kernel;
	}

	@Test
	public void getScaleNormalizesUnlessSumIsZero() {
		assertEquals(0.25, ConvolutionCalculator.getScale(new float[] {1,2,1}), 0);
		assertEquals(1.0, ConvolutionCalculator.getScale(new float[] {-1,0,1}), 0);
	}

	@Test
	public void twoDimensionalNormalizedWithReplicatedEdges() {
		FloatProcessor ip = image();
		assertTrue(ConvolutionCalculator.convolve2D(ip, ones(9), 3, 3, 1.0/9, null, null));
		assertPixels(new float[] {21/9f,3,33/9f, 39/9f,5,51/9f, 57/9f,7,69/9f}, ip);
	}

	@Test
	public void horizontalKernel() {
		FloatProcessor ip = image();
		ConvolutionCalculator.convolve1D(ip, ones(3), 3, 1, 1.0, null, null);
		assertPixels(new float[] {4,6,8, 13,15,17, 22,24,26}, ip);
	}

	@Test
	public void verticalKernel() {
		FloatProcessor ip = image();
		ConvolutionCalculator.convolve1D(ip, ones(3), 1, 3, 1.0, null, null);
		assertPixels(new float[] {6,9,12, 12,15,18, 18,21,24}, ip);
	}

	@Test
	public void onlyRoiIsChanged() {
		FloatProcessor ip = image();
		ip.setRoi(1, 1, 1, 1);
		ConvolutionCalculator.convolve2D(ip, ones(9), 3, 3, 1.0, null, null);
		assertPixels(new float[] {1,2,3, 4,45,6, 7,8,9}, ip);
	}

	@Test
	public void progressIsReportedForEachRow() {
		final List<Double> fractions = new ArrayList<Double>();
		ConvolutionCalculator.Progress progress = new ConvolutionCalculator.Progress() {
			public void update(double fraction) {fractions.add(fraction);}
		};
		ConvolutionCalculator.convolve2D(image(), ones(9), 3, 3, 1.0, null, progress);
		assertEquals(java.util.Arrays.asList(0.0, 1/3.0, 2/3.0), fractions);
	}

	@Test
	public void cancellationStopsTheCalculation() {
		ConvolutionCalculator.Cancellation cancelled = new ConvolutionCalculator.Cancellation() {
			public boolean isCancelled() {return true;}
		};
		FloatProcessor ip = image();
		assertFalse(ConvolutionCalculator.convolve2D(ip, ones(9), 3, 3, 1.0, cancelled, null));
		assertFalse(ConvolutionCalculator.convolve1D(ip, ones(3), 3, 1, 1.0, cancelled, null));
		assertPixels((float[])image().getPixels(), ip);
	}
}
