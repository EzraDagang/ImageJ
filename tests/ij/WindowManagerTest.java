package ij;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class WindowManagerTest {

	private final List<String> log = new ArrayList<String>();

	private class LoggingImage extends ImagePlus {
		@Override public void trimProcessor() {log.add("trim");}
		@Override public void saveRoi() {log.add("saveRoi");}
	}

	private class Effects implements WindowManager.ActivationEffects {
		boolean recording, macro;
		public void resetUndo() {log.add("resetUndo");}
		public void updateMenus() {log.add("updateMenus");}
		public boolean isRecording() {return recording;}
		public boolean isMacro() {return macro;}
		public void recordSelection(String title) {log.add("record " + title);}
	}

	private void activate(ImagePlus previous, boolean keepUndoBuffers, boolean recording, boolean macro) {
		Effects effects = new Effects();
		effects.recording = recording;
		effects.macro = macro;
		ImagePlus next = new ImagePlus();
		next.setTitle("next");
		WindowManager.applyActivation(previous, next, keepUndoBuffers, effects, () -> log.add("bookkeeping"));
	}

	private void assertLog(String... expected) {
		assertEquals(Arrays.asList(expected), log);
	}

	@Test public void runsEffectsInOrder() {
		activate(new LoggingImage(), false, true, false);
		assertLog("trim", "saveRoi", "resetUndo", "bookkeeping", "updateMenus", "record next");
	}

	@Test public void keepsUndoBuffersWhenRequested() {
		activate(new LoggingImage(), true, false, false);
		assertLog("saveRoi", "resetUndo", "bookkeeping", "updateMenus");
	}

	@Test public void skipsReleaseWithoutPreviousImage() {
		activate(null, false, false, false);
		assertLog("resetUndo", "bookkeeping", "updateMenus");
	}

	@Test public void doesNotRecordInsideMacro() {
		activate(null, false, true, true);
		assertLog("resetUndo", "bookkeeping", "updateMenus");
	}

	@Test public void ignoresNullWindow() {
		Object before = WindowManager.getCurrentWindow();
		WindowManager.setCurrentWindow(null);
		assertEquals(before, WindowManager.getCurrentWindow());
	}
}
