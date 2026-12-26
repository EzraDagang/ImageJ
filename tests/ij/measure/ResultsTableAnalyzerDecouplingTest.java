package ij.measure;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.filter.Analyzer;
import ij.process.ByteProcessor;

import java.awt.Rectangle;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.CodeSource;
import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

/**
 * Verifies elimination of the circular dependency between {@link ResultsTable}
 * and {@link Analyzer}, including precision defaults, independent table
 * isolation, and shared table identity under both initialization orders.
 */
public class ResultsTableAnalyzerDecouplingTest {

	/**
	 * Child-first ClassLoader for ij.* classes that records every loaded ij.*
	 * class so tests can verify true static initialization order and confirm
	 * that ResultsTable never triggers Analyzer class loading.
	 */
	private static class IsolatedIjClassLoader extends ClassLoader {
		private final URL[] urls;
		private final Set loadedClasses = new HashSet();

		IsolatedIjClassLoader(URL[] urls, ClassLoader parent) {
			super(parent);
			this.urls = urls;
		}

		boolean isLoaded(String name) {
			return loadedClasses.contains(name);
		}

		protected synchronized Class loadClass(String name, boolean resolve) throws ClassNotFoundException {
			if (name.startsWith("ij.")) {
				Class c = findLoadedClass(name);
				if (c == null) {
					c = defineIjClass(name);
					loadedClasses.add(name);
				}
				if (resolve)
					resolveClass(c);
				return c;
			}
			return super.loadClass(name, resolve);
		}

		private Class defineIjClass(String name) throws ClassNotFoundException {
			String resourcePath = name.replace('.', '/') + ".class";
			URLClassLoader reader = new URLClassLoader(urls, null);
			InputStream in = reader.getResourceAsStream(resourcePath);
			if (in == null)
				throw new ClassNotFoundException(name);
			try {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buf = new byte[4096];
				int n;
				while ((n = in.read(buf)) != -1)
					out.write(buf, 0, n);
				byte[] bytes = out.toByteArray();
				return defineClass(name, bytes, 0, bytes.length);
			} catch (IOException e) {
				throw new ClassNotFoundException(name, e);
			} finally {
				try {
					in.close();
				} catch (IOException ignored) {
				}
			}
		}
	}

	private static IsolatedIjClassLoader newIsolatedClassLoader() {
		CodeSource cs = ResultsTable.class.getProtectionDomain().getCodeSource();
		assertNotNull("Expected ResultsTable CodeSource URL", cs);
		return new IsolatedIjClassLoader(new URL[] { cs.getLocation() }, ResultsTable.class.getClassLoader());
	}

	@Test
	public void testResultsTableInitializedBeforeAnalyzer() throws Exception {
		IsolatedIjClassLoader loader = newIsolatedClassLoader();

		// 1. Initialize ResultsTable first; Analyzer must NOT be loaded.
		Class rtClass = Class.forName("ij.measure.ResultsTable", true, loader);
		assertFalse("Initializing ResultsTable must not load Analyzer",
			loader.isLoaded("ij.plugin.filter.Analyzer"));

		Method getDefaultPrecision = rtClass.getMethod("getDefaultPrecision");
		Method setDefaultPrecision = rtClass.getMethod("setDefaultPrecision", new Class[] { int.class });
		Method getResultsTable = rtClass.getMethod("getResultsTable");
		Method showRowNumbersSet = rtClass.getMethod("showRowNumbers", new Class[] { boolean.class });
		Method showRowNumbersGet = rtClass.getMethod("showRowNumbers");
		Method addRow = rtClass.getMethod("addRow");
		Method addValue = rtClass.getMethod("addValue", new Class[] { String.class, double.class });
		Method getStringValue = rtClass.getMethod("getStringValue", new Class[] { String.class, int.class });
		Method size = rtClass.getMethod("size");

		int initialDefaultPrecision = ((Integer) getDefaultPrecision.invoke(null)).intValue();
		assertTrue("Default precision should be in [0, 9]", initialDefaultPrecision >= 0 && initialDefaultPrecision <= 9);

		// Raise default precision and verify new standalone table picks it up without loading Analyzer.
		setDefaultPrecision.invoke(null, new Object[] { Integer.valueOf(5) });
		Object standalone = rtClass.getDeclaredConstructor().newInstance();
		addRow.invoke(standalone);
		addValue.invoke(standalone, new Object[] { "X", Double.valueOf(1.234567) });
		assertEquals("1.23457", getStringValue.invoke(standalone, new Object[] { "X", Integer.valueOf(0) }));

		// Independent table allows hiding row numbers and remains isolated from shared table.
		showRowNumbersSet.invoke(standalone, new Object[] { Boolean.FALSE });
		assertFalse(((Boolean) showRowNumbersGet.invoke(standalone)).booleanValue());
		assertFalse("Constructing and configuring standalone ResultsTable must not load Analyzer",
			loader.isLoaded("ij.plugin.filter.Analyzer"));

		// Lazily obtain shared ResultsTable — still without loading Analyzer.
		Object sharedFromRt = getResultsTable.invoke(null);
		assertNotNull(sharedFromRt);
		assertNotSame(standalone, sharedFromRt);
		assertEquals(0, ((Integer) size.invoke(sharedFromRt)).intValue());
		assertTrue("Shared ResultsTable must show row numbers by default",
			((Boolean) showRowNumbersGet.invoke(sharedFromRt)).booleanValue());
		showRowNumbersSet.invoke(sharedFromRt, new Object[] { Boolean.FALSE });
		assertTrue("Shared ResultsTable must reject disabling row numbers",
			((Boolean) showRowNumbersGet.invoke(sharedFromRt)).booleanValue());
		assertFalse("ResultsTable.getResultsTable() must not load Analyzer",
			loader.isLoaded("ij.plugin.filter.Analyzer"));

		// 2. Now initialize Analyzer and confirm shared table identity & synchronized precision.
		Class analyzerClass = Class.forName("ij.plugin.filter.Analyzer", true, loader);
		Method analyzerGetRT = analyzerClass.getMethod("getResultsTable");
		Method analyzerGetPrecision = analyzerClass.getMethod("getPrecision");

		Object sharedFromAnalyzer = analyzerGetRT.invoke(null);
		assertSame("Analyzer and ResultsTable must expose the same shared table instance",
			sharedFromRt, sharedFromAnalyzer);
		assertEquals(5, ((Integer) analyzerGetPrecision.invoke(null)).intValue());
		assertEquals(5, analyzerClass.getField("precision").getInt(null));
	}

	@Test
	public void testAnalyzerInitializedBeforeResultsTable() throws Exception {
		IsolatedIjClassLoader loader = newIsolatedClassLoader();

		// 1. Initialize Analyzer first.
		Class analyzerClass = Class.forName("ij.plugin.filter.Analyzer", true, loader);
		Class rtClass = Class.forName("ij.measure.ResultsTable", false, loader);

		Method analyzerGetRT = analyzerClass.getMethod("getResultsTable");
		Method analyzerSetRT = analyzerClass.getMethod("setResultsTable", new Class[] { rtClass });
		Method analyzerGetPrecision = analyzerClass.getMethod("getPrecision");
		Method analyzerSetPrecision = analyzerClass.getMethod("setPrecision", new Class[] { int.class });
		Method rtGetRT = rtClass.getMethod("getResultsTable");
		Method rtGetDefaultPrecision = rtClass.getMethod("getDefaultPrecision");
		Method showRowNumbersSet = rtClass.getMethod("showRowNumbers", new Class[] { boolean.class });
		Method showRowNumbersGet = rtClass.getMethod("showRowNumbers");
		Method addRow = rtClass.getMethod("addRow");
		Method addValue = rtClass.getMethod("addValue", new Class[] { String.class, double.class });
		Method getStringValue = rtClass.getMethod("getStringValue", new Class[] { String.class, int.class });
		Method size = rtClass.getMethod("size");

		Object sharedFromAnalyzer = analyzerGetRT.invoke(null);
		Object sharedFromRt = rtGetRT.invoke(null);
		assertNotNull(sharedFromAnalyzer);
		assertSame("Shared table identity must hold when Analyzer loads first",
			sharedFromAnalyzer, sharedFromRt);
		assertEquals(rtGetDefaultPrecision.invoke(null), analyzerGetPrecision.invoke(null));

		// Update precision via Analyzer and verify propagation to new independent ResultsTables.
		analyzerSetPrecision.invoke(null, new Object[] { Integer.valueOf(6) });
		assertEquals(6, ((Integer) rtGetDefaultPrecision.invoke(null)).intValue());
		assertEquals(6, analyzerClass.getField("precision").getInt(null));

		Object standalone = rtClass.getDeclaredConstructor().newInstance();
		assertNotSame(sharedFromAnalyzer, standalone);
		addRow.invoke(standalone);
		addValue.invoke(standalone, new Object[] { "V", Double.valueOf(2.12345678) });
		assertEquals("2.123457", getStringValue.invoke(standalone, new Object[] { "V", Integer.valueOf(0) }));
		assertEquals(0, ((Integer) size.invoke(sharedFromAnalyzer)).intValue());

		// Independent table isolation vs shared table row-number guard.
		showRowNumbersSet.invoke(standalone, new Object[] { Boolean.FALSE });
		assertFalse(((Boolean) showRowNumbersGet.invoke(standalone)).booleanValue());
		showRowNumbersSet.invoke(sharedFromAnalyzer, new Object[] { Boolean.FALSE });
		assertTrue(((Boolean) showRowNumbersGet.invoke(sharedFromAnalyzer)).booleanValue());

		// Replacing shared table via Analyzer.setResultsTable updates both accessors.
		Object replacement = rtClass.getDeclaredConstructor().newInstance();
		analyzerSetRT.invoke(null, new Object[] { replacement });
		assertSame(replacement, analyzerGetRT.invoke(null));
		assertSame(replacement, rtGetRT.invoke(null));

		// Passing null creates a fresh shared table visible through both accessors.
		analyzerSetRT.invoke(null, new Object[] { null });
		Object freshShared = analyzerGetRT.invoke(null);
		assertNotNull(freshShared);
		assertNotSame(replacement, freshShared);
		assertSame(freshShared, rtGetRT.invoke(null));
	}

	@Test
	public void testPrecisionDefaultsAndClamping() {
		int original = ResultsTable.getDefaultPrecision();
		try {
			ResultsTable.setDefaultPrecision(-5);
			assertEquals(0, ResultsTable.getDefaultPrecision());
			assertEquals(0, Analyzer.getPrecision());

			// New ResultsTable keeps minimum precision of 3 when defaultPrecision < 3 (ImageJ contract).
			ResultsTable lowPrecTable = new ResultsTable();
			lowPrecTable.addRow();
			lowPrecTable.addValue("Val", 1.23456);
			assertEquals("1.235", lowPrecTable.getStringValue("Val", 0));

			Analyzer.setPrecision(42);
			assertEquals(9, ResultsTable.getDefaultPrecision());
			assertEquals(9, Analyzer.getPrecision());
			assertEquals(9, Analyzer.precision);

			Analyzer.setPrecision(4);
			assertEquals(4, ResultsTable.getDefaultPrecision());
			ResultsTable prec4Table = new ResultsTable();
			prec4Table.addRow();
			prec4Table.addValue("Val", 1.23456);
			assertEquals("1.2346", prec4Table.getStringValue("Val", 0));
		} finally {
			Analyzer.setPrecision(original);
		}
	}

	@Test
	public void testIndependentTableIsolationAndSharedIdentity() {
		ResultsTable originalShared = ResultsTable.getResultsTable();
		try {
			assertSame(Analyzer.getResultsTable(), originalShared);

			ResultsTable independent = new ResultsTable();
			assertNotSame(originalShared, independent);

			independent.showRowNumbers(false);
			assertFalse(independent.showRowNumbers());

			int sharedCountBefore = originalShared.size();
			independent.addRow();
			independent.addValue("Area", 99.0);
			assertEquals(sharedCountBefore, originalShared.size());

			originalShared.showRowNumbers(false);
			assertTrue(originalShared.showRowNumbers());

			Analyzer.setUnsavedMeasurements(true);
			assertTrue(ResultsTable.hasUnsavedMeasurements());
			Analyzer.setUnsavedMeasurements(false);
			assertFalse(ResultsTable.hasUnsavedMeasurements());
		} finally {
			Analyzer.setResultsTable(originalShared);
		}
	}

	@Test
	public void testUpdateColumnsWithoutLoadingAnalyzer() throws Exception {
		// Verify ResultsTable.update() populates expected headings directly and works without Analyzer.
		int measurements =
			Measurements.AREA + Measurements.MEAN + Measurements.STD_DEV + Measurements.MODE +
			Measurements.MIN_MAX + Measurements.CENTROID + Measurements.CENTER_OF_MASS +
			Measurements.PERIMETER + Measurements.RECT + Measurements.ELLIPSE +
			Measurements.SHAPE_DESCRIPTORS + Measurements.FERET + Measurements.INTEGRATED_DENSITY +
			Measurements.MEDIAN + Measurements.SKEWNESS + Measurements.KURTOSIS +
			Measurements.AREA_FRACTION + Measurements.LABELS;

		ByteProcessor proc = new ByteProcessor(2, 3, new byte[] { 1, 2, 3, 4, 5, 6 }, null);
		ImagePlus imp = new ImagePlus("TestImg", proc);
		Roi roi = new Roi(new Rectangle(0, 0, 1, 1));

		ResultsTable rt = new ResultsTable();
		rt.update(measurements, imp, roi);

		assertEquals("Area", rt.getColumnHeading(ResultsTable.AREA));
		assertEquals("Mean", rt.getColumnHeading(ResultsTable.MEAN));
		assertEquals("StdDev", rt.getColumnHeading(ResultsTable.STD_DEV));
		assertEquals("Mode", rt.getColumnHeading(ResultsTable.MODE));
		assertEquals("Min", rt.getColumnHeading(ResultsTable.MIN));
		assertEquals("Max", rt.getColumnHeading(ResultsTable.MAX));
		assertEquals("Perim.", rt.getColumnHeading(ResultsTable.PERIMETER));
		assertEquals("Circ.", rt.getColumnHeading(ResultsTable.CIRCULARITY));
		assertEquals("Feret", rt.getColumnHeading(ResultsTable.FERET));
		assertEquals("IntDen", rt.getColumnHeading(ResultsTable.INTEGRATED_DENSITY));
		assertEquals("RawIntDen", rt.getColumnHeading(ResultsTable.RAW_INTEGRATED_DENSITY));
		assertEquals("%Area", rt.getColumnHeading(ResultsTable.AREA_FRACTION));
		assertEquals("Solidity", rt.getColumnHeading(ResultsTable.SOLIDITY));
		assertNotNull("LABELS measurement should initialize row labels", rt.getRowLabels());

		// Also prove in an isolated ClassLoader that ResultsTable.update() does not load Analyzer.
		IsolatedIjClassLoader loader = newIsolatedClassLoader();
		Class rtClass = Class.forName("ij.measure.ResultsTable", true, loader);
		Class impClass = Class.forName("ij.ImagePlus", true, loader);
		Class roiClass = Class.forName("ij.gui.Roi", true, loader);
		Object isoRt = rtClass.getDeclaredConstructor().newInstance();
		Method updateMethod = rtClass.getMethod("update", new Class[] { int.class, impClass, roiClass });
		updateMethod.invoke(isoRt, new Object[] { Integer.valueOf(Measurements.AREA + Measurements.MEAN), null, null });
		assertFalse("ResultsTable.update() must not load Analyzer",
			loader.isLoaded("ij.plugin.filter.Analyzer"));
	}
}
