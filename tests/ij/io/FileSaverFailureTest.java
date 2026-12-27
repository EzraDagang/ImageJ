package ij.io;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;

import javax.imageio.ImageIO;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import ij.ImagePlus;
import ij.ImageStack;
import ij.process.ByteProcessor;

/** Checks that saving as GIF, JPEG and PNG reports the real result (issue #15). */
public class FileSaverFailureTest {

	@Rule
	public TemporaryFolder tmp = new TemporaryFolder();

	private ImagePlus imp;
	private FileSaver saver;

	@Before
	public void setUp() throws Exception {
		use(new ImagePlus("old.tif", new ByteProcessor(8, 8)));
	}

	/** Sets up an image that was opened from old/old.tif, edited, and is now being
		saved as new/new.img. The Save As dialog normally sets this name and folder. */
	private void use(ImagePlus image) throws Exception {
		imp = image;
		FileInfo fi = new FileInfo();
		fi.fileName = "old.tif";
		fi.directory = "old/";
		imp.setFileInfo(fi);
		imp.changes = true;
		saver = new FileSaver(imp);
		setField("name", "new.img");
		setField("directory", "new/");
	}

	private void setField(String field, String value) throws Exception {
		Field f = FileSaver.class.getDeclaredField(field);
		f.setAccessible(true);
		f.set(saver, value);
	}

	private void useStack() throws Exception {
		ImageStack stack = new ImageStack(8, 8);
		stack.addSlice(new ByteProcessor(8, 8));
		stack.addSlice(new ByteProcessor(8, 8));
		use(new ImagePlus("old.tif", stack));
	}

	/** A path inside a folder that does not exist, so every writer must fail. */
	private String badPath(String ext) {
		return new File(new File(tmp.getRoot(), "missing"), "a" + ext).getPath();
	}

	private String goodPath(String ext) {
		return new File(tmp.getRoot(), "a" + ext).getPath();
	}

	private void assertFailed(boolean result) {
		assertFalse("save should return false when the write fails", result);
		assertTrue("image must stay marked as unsaved", imp.changes);
		assertEquals("old.tif", imp.getTitle());
		assertEquals("old.tif", imp.getOriginalFileInfo().fileName);
		assertEquals("old/", imp.getOriginalFileInfo().directory);
	}

	private void assertSaved(boolean result, String path) throws Exception {
		assertTrue(result);
		assertFalse("image should be marked as saved", imp.changes);
		assertEquals("new.img", imp.getTitle());
		assertEquals("new.img", imp.getOriginalFileInfo().fileName);
		assertEquals("new/", imp.getOriginalFileInfo().directory);
		BufferedImage saved = ImageIO.read(new File(path));
		assertNotNull("file should be readable", saved);
		assertEquals(8, saved.getWidth());
		assertEquals(8, saved.getHeight());
	}

	@Test public void gifFailure() { assertFailed(saver.saveAsGif(badPath(".gif"))); }
	@Test public void gifStackFailure() throws Exception { useStack(); assertFailed(saver.saveAsGif(badPath(".gif"))); }
	@Test public void jpegFailure() { assertFailed(saver.saveAsJpeg(badPath(".jpg"))); }
	@Test public void pngFailure() { assertFailed(saver.saveAsPng(badPath(".png"))); }

	/** The target is a non-empty folder, so the finished file cannot replace it. */
	@Test public void jpegReplaceFailure() throws Exception {
		File target = tmp.newFolder("a.jpg");
		assertTrue(new File(target, "x").createNewFile());
		assertFailed(saver.saveAsJpeg(target.getPath()));
	}

	@Test public void gifSuccess() throws Exception { String p = goodPath(".gif"); assertSaved(saver.saveAsGif(p), p); }
	@Test public void gifStackSuccess() throws Exception { useStack(); String p = goodPath(".gif"); assertSaved(saver.saveAsGif(p), p); }
	@Test public void jpegSuccess() throws Exception { String p = goodPath(".jpg"); assertSaved(saver.saveAsJpeg(p), p); }
	@Test public void pngSuccess() throws Exception { String p = goodPath(".png"); assertSaved(saver.saveAsPng(p), p); }

	@Test public void jpegOverwriteSuccess() throws Exception {
		String p = goodPath(".jpg");
		assertTrue(new File(p).createNewFile());
		assertSaved(saver.saveAsJpeg(p), p);
	}

	/** 16-bit images lose data as JPEG, so they stay marked as unsaved. */
	@Test public void jpeg16BitStaysUnsaved() throws Exception {
		use(new ImagePlus("old.tif", new ij.process.ShortProcessor(8, 8)));
		assertTrue(saver.saveAsJpeg(goodPath(".jpg")));
		assertTrue(imp.changes);
	}
}
