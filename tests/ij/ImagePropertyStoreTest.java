package ij;

import static org.junit.Assert.*;

import java.util.Properties;
import org.junit.Test;

public class ImagePropertyStoreTest {

	@Test
	public void createReplaceRetrieveAndRemoveObjects() {
		ImagePropertyStore store = new ImagePropertyStore();
		assertNull(store.getTable());
		assertNull(store.get("a"));
		store.set("a", 1);
		assertEquals(1, store.get("a"));
		store.set("a", 2);
		assertEquals(2, store.get("a"));
		store.set("a", null);
		assertNull(store.get("a"));
	}

	@Test
	public void createReplaceRetrieveAndRemoveStrings() {
		ImagePropertyStore store = new ImagePropertyStore();
		assertNull(store.getStringTable());
		assertTrue(store.setString("a", "x"));
		assertTrue(store.setString("a", "y"));
		assertEquals("y", store.getString("a"));
		assertFalse(store.setString("a", ""));
		assertNull(store.getString("a"));
		store.clearStrings();
		assertNull(store.getStringTable());
	}

	@Test
	public void shallowCopySharesTablesButNotReplacements() {
		ImagePropertyStore store = new ImagePropertyStore();
		store.set("a", 1);
		ImagePropertyStore copy = store.shallowCopy();
		assertSame(store.getTable(), copy.getTable());
		copy.setTable(new Properties());
		assertEquals(1, store.get("a"));
	}
}
