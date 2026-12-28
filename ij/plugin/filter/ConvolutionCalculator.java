package ij.plugin.filter;
import ij.process.FloatProcessor;
import java.awt.Rectangle;

/** The numerical part of the Convolver plugin. It has no dependency on the
	user interface or on plugin state, so it can be used in batch jobs and
	tested headless.<p>
	Both convolve methods modify the pixels of the image in place, inside its
	rectangular ROI. Input values are read from the snapshot if the image has
	one, and from a copy of the pixels otherwise. Pixels outside the image take
	the value of the nearest edge pixel. */
public class ConvolutionCalculator {

	/** Allows the caller to stop a calculation. */
	public interface Cancellation {
		/** Called before each row, and before each pixel in convolve2D(). */
		boolean isCancelled();
	}

	/** Receives the progress of a calculation. */
	public interface Progress {
		/** Called before each row with the fraction (0 to less than 1) of rows done. */
		void update(double fraction);
	}

	/** Returns the factor that normalizes 'kernel': 1/sum, or 1 if the sum is zero. */
	public static double getScale(float[] kernel) {
		double scale = 1.0;
		double sum = 0.0;
		for (int i=0; i<kernel.length; i++)
			sum += kernel[i];
		if (sum!=0.0)
			scale = 1.0/sum;
		return scale;
	}

	/** Convolves with a kernel of odd width 'kw' and odd height 'kh'.
		'cancellation' and 'progress' may be null. Returns false if cancelled,
		in which case the image is left partly processed. */
	public static boolean convolve2D(FloatProcessor ip, float[] kernel, int kw, int kh, double scale,
			Cancellation cancellation, Progress progress) {
		int width = ip.getWidth();
		int height = ip.getHeight();
		Rectangle r = ip.getRoi();
		int x1 = r.x;
		int y1 = r.y;
		int x2 = x1 + r.width;
		int y2 = y1 + r.height;
		int uc = kw/2;
		int vc = kh/2;
		float[] pixels = (float[])ip.getPixels();
		float[] pixels2 = getInput(ip);
		double sum;
		int offset, i;
		boolean edgePixel;
		int xedge = width-uc;
		int yedge = height-vc;
		for (int y=y1; y<y2; y++) {
			if (progress!=null)
				progress.update((y-y1)/(double)(y2-y1));
			if (cancellation!=null && cancellation.isCancelled())
				return false;
			for (int x=x1; x<x2; x++) {
				if (cancellation!=null && cancellation.isCancelled())
					return false;
				sum = 0.0;
				i = 0;
				edgePixel = y<vc || y>=yedge || x<uc || x>=xedge;
				for (int v=-vc; v <= vc; v++) {
					offset = x+(y+v)*width;
					for(int u = -uc; u <= uc; u++) {
						if (edgePixel)
							sum += getPixel(x+u, y+v, pixels2, width, height)*kernel[i++];
						else
							sum += pixels2[offset+u]*kernel[i++];
					}
				}
				pixels[x+y*width] = (float)(sum*scale);
			}
		}
		return true;
	}

	/** Convolves with a one-dimensional kernel: vertical if 'kw' is 1, horizontal
		otherwise. 'cancellation' and 'progress' may be null and are only checked
		between rows. Returns false if cancelled. */
	public static boolean convolve1D(FloatProcessor ip, float[] kernel, int kw, int kh, double scale,
			Cancellation cancellation, Progress progress) {
		int width = ip.getWidth();
		int height = ip.getHeight();
		Rectangle r = ip.getRoi();
		int x1 = r.x;
		int y1 = r.y;
		int x2 = x1 + r.width;
		int y2 = y1 + r.height;
		int uc = kw/2;
		int vc = kh/2;
		float[] pixels = (float[])ip.getPixels();
		float[] pixels2 = getInput(ip);
		boolean vertical = kw==1;
		double sum;
		int offset, i;
		boolean edgePixel;
		int xedge = width-uc;
		int yedge = height-vc;
		for(int y=y1; y<y2; y++) {
			if (progress!=null)
				progress.update((y-y1)/(double)(y2-y1));
			if (cancellation!=null && cancellation.isCancelled())
				return false;
			for(int x=x1; x<x2; x++) {
				sum = 0.0;
				i = 0;
				if (vertical) {
					edgePixel = y<vc || y>=yedge;
					offset = x+(y-vc)*width;
					for(int v=-vc; v<=vc; v++) {
						if (edgePixel)
							sum += getPixel(x+uc, y+v, pixels2, width, height)*kernel[i++];
						else
							sum += pixels2[offset+uc]*kernel[i++];
						offset += width;
					}
				} else {
					edgePixel = x<uc || x>=xedge;
					offset = x+(y-vc)*width;
					for(int u = -uc; u<=uc; u++) {
						if (edgePixel)
							sum += getPixel(x+u, y+vc, pixels2, width, height)*kernel[i++];
						else
							sum += pixels2[offset+u]*kernel[i++];
					}
				}
				pixels[x+y*width] = (float)(sum*scale);
			}
		}
		return true;
	}

	private static float[] getInput(FloatProcessor ip) {
		float[] input = (float[])ip.getSnapshotPixels();
		return input!=null ? input : (float[])ip.getPixelsCopy();
	}

	private static float getPixel(int x, int y, float[] pixels, int width, int height) {
		if (x<=0) x = 0;
		if (x>=width) x = width-1;
		if (y<=0) y = 0;
		if (y>=height) y = height-1;
		return pixels[x+y*width];
	}

}
