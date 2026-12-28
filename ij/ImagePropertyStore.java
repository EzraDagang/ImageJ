package ij;

import java.util.Properties;

/** Holds the two property tables of an ImagePlus: object properties
	(setProperty) and persistent string properties (setProp). Has no
	window, stack or plugin dependencies. Tables are created when first
	needed, and are returned as live references rather than copies. */
class ImagePropertyStore {
	private Properties properties;
	private Properties stringProperties;

	/** Returns the object stored under 'key', or null. */
	Object get(String key) {
		return properties==null ? null : properties.get(key);
	}

	/** Stores an object, or removes the key if 'value' is null. */
	void set(String key, Object value) {
		if (properties==null)
			properties = new Properties();
		if (value==null)
			properties.remove(key);
		else
			properties.put(key, value);
	}

	/** Returns the object table. May return null. */
	Properties getTable() {
		return properties;
	}

	/** Uses 'table' (which may be null) as the object table. */
	void setTable(Properties table) {
		properties = table;
	}

	/** Returns the string stored under 'key', or null. */
	String getString(String key) {
		return stringProperties==null ? null : stringProperties.getProperty(key);
	}

	/** Stores a string, or removes the key if 'value' is null or empty.
		Returns true if a value was stored. */
	boolean setString(String key, String value) {
		if (stringProperties==null)
			stringProperties = new Properties();
		if (value==null || value.length()==0) {
			stringProperties.remove(key);
			return false;
		}
		stringProperties.setProperty(key, value);
		return true;
	}

	/** Returns the string table. May return null. */
	Properties getStringTable() {
		return stringProperties;
	}

	/** Returns the string table, creating it if needed. */
	Properties getOrCreateStringTable() {
		if (stringProperties==null)
			stringProperties = new Properties();
		return stringProperties;
	}

	/** Discards the string table. */
	void clearStrings() {
		stringProperties = null;
	}

	/** Returns a new store that shares this store's tables. */
	ImagePropertyStore shallowCopy() {
		ImagePropertyStore copy = new ImagePropertyStore();
		copy.properties = properties;
		copy.stringProperties = stringProperties;
		return copy;
	}
}
