package ij.plugin;

/** Declare this marker directly on a plugin class if all its commands may run
 *  while another thread owns the current image's lock. Subclasses must opt in
 *  separately because they can change command behavior. */
public interface AllowedWithLockedImage {
}
