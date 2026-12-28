package ij;

import static org.junit.Assert.*;

import ij.process.ByteProcessor;
import org.junit.Test;

/** Public property API of ImagePlus. */
public class ImagePlusPropertyTest {

	private static ImagePlus image() {
		return new ImagePlus("test", new ByteProcessor(2, 2));
	}

	@Test
	public void objectProperties() {
		ImagePlus imp = image();
		assertNull(imp.getProperties());
		imp.setProperty("a", 1);
		imp.setProperty("a", 2);
		assertEquals(2, imp.getProperty("a"));
		imp.setProperty("a", null);
		assertNull(imp.getProperty("a"));
		imp.flush();
		assertNull(imp.getProperties());
	}

	@Test
	public void stringProperties() {
		ImagePlus imp = image();
		assertNull(imp.getPropertiesAsArray());
		imp.setProp("a", "x");
		imp.setProp("a", "y");
		assertEquals("y", imp.getProp("a"));
		imp.setProp("a", (String)null);
		assertNull(imp.getProp("a"));
		imp.setProp("old", "1");
		imp.setProperties(new String[] {"new", "2"});
		assertNull(imp.getProp("old"));
		assertEquals(2, imp.getNumericProp("new"), 0);
	}

	@Test
	public void imagePropertiesTableIsLive() {
		ImagePlus imp = image();
		imp.getImageProperties().setProperty("a", "x");
		assertEquals("x", imp.getProp("a"));
	}

	@Test
	public void infoFallback() {
		ImagePlus imp = image();
		imp.setProperty("Info", "Width: 5");
		assertEquals("5", imp.getProp("Width"));
		assertTrue(Double.isNaN(imp.getNumericProp("Width")));
	}

	@Test
	public void cloneSharesExistingTablesOnly() {
		ImagePlus imp = image();
		imp.setProperty("a", 1);
		ImagePlus copy = (ImagePlus)imp.clone();
		copy.setProperty("b", 2);
		assertEquals(2, imp.getProperty("b"));
		copy.setProp("s", "x");
		assertNull(imp.getProp("s"));
		copy.flush();
		assertEquals(1, imp.getProperty("a"));
	}

	@Test
	public void stackReplacementKeepsProperties() {
		ImagePlus imp = image();
		imp.setProperty("a", 1);
		imp.setProp("s", "x");
		ImageStack stack = new ImageStack(2, 2);
		stack.addSlice(new ByteProcessor(2, 2));
		stack.addSlice(new ByteProcessor(2, 2));
		imp.setStack(stack);
		assertEquals(1, imp.getProperty("a"));
		assertEquals("x", imp.getProp("s"));
	}
}
