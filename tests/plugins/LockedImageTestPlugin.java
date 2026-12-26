package plugins;

import ij.plugin.AllowedWithLockedImage;
import ij.plugin.PlugIn;

public class LockedImageTestPlugin implements PlugIn, AllowedWithLockedImage {
	static {
		Probe.initialized = true;
	}

	public static class Probe {
		public static boolean initialized;
	}

	public static class UnmarkedSubclass extends LockedImageTestPlugin {}

	public void run(String arg) {
		throw new AssertionError("Eligibility checks must not run the plugin");
	}
}
