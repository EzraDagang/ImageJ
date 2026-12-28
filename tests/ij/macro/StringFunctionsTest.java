package ij.macro;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.regex.PatternSyntaxException;

import org.junit.Test;

/**
 * Unit tests for {@link StringFunctions}, and macro tests which check that
 * {@link Functions} still parses arguments and reports errors correctly.
 */
public class StringFunctionsTest {

	// ---- extracted operations, tested without an Interpreter ----

	@Test
	public void testSubstring() {
		assertEquals("ell", StringFunctions.substring("hello", 1, 4));
		assertEquals("", StringFunctions.substring("hello", 5, 5));
	}

	@Test
	public void testSubstringInvalidRange() {
		assertSubstringError("beginIndex>endIndex", 4, 2);
		assertSubstringError("Index (-1) is outside of the 0-5 range", -1, 2);
		assertSubstringError("Index (9) is outside of the 0-5 range", 0, 9);
	}

	private void assertSubstringError(String message, int begin, int end) {
		try {
			StringFunctions.substring("hello", begin, end);
		} catch (StringIndexOutOfBoundsException e) {
			assertEquals(message, e.getMessage());
			return;
		}
		fail("Exception expected: "+message);
	}

	@Test
	public void testIndexOf() {
		assertEquals(2, StringFunctions.indexOf("hello", "l"));
		assertEquals(-1, StringFunctions.indexOf("hello", "z"));
		assertEquals(3, StringFunctions.indexOf("hello", "l", 3));
		assertEquals(-1, StringFunctions.indexOf("", "a"));
	}

	@Test
	public void testIndexOfInvalidFromIndex() {
		try {
			StringFunctions.indexOf("hello", "l", 5);
		} catch (StringIndexOutOfBoundsException e) {
			assertEquals("Index (5) is outside of the 0-4 range", e.getMessage());
			return;
		}
		fail("Exception expected");
	}

	@Test
	public void testStartsWithEndsWith() {
		assertTrue(StringFunctions.startsWith("image.tif", "image"));
		assertFalse(StringFunctions.startsWith("image.tif", "tif"));
		assertTrue(StringFunctions.endsWith("image.tif", ".tif"));
		assertFalse(StringFunctions.endsWith("image.tif", "image"));
	}

	@Test
	public void testCharCodeAt() {
		assertEquals(65, StringFunctions.charCodeAt("AB", 0));
		try {
			StringFunctions.charCodeAt("AB", 2);
		} catch (StringIndexOutOfBoundsException e) {
			assertEquals("Index (2) is outside of the 0-1 range", e.getMessage());
			return;
		}
		fail("Exception expected");
	}

	@Test
	public void testReplaceOneCharacterIsLiteral() {
		assertEquals("a-b-c", StringFunctions.replace("a.b.c", ".", "-"));
		assertEquals("a$1b", StringFunctions.replace("a.b", ".", "$1"));
	}

	@Test
	public void testReplaceLongerTargetIsRegex() {
		assertEquals("a-b", StringFunctions.replace("aXXb", "X+", "-"));
		assertEquals("b=a", StringFunctions.replace("a=b", "(.)=(.)", "$2=$1"));
	}

	@Test(expected=PatternSyntaxException.class)
	public void testReplaceInvalidRegex() {
		StringFunctions.replace("aa", "(x", "y");
	}

	@Test
	public void testMatches() {
		assertTrue(StringFunctions.matches("abc", "a.*"));
		assertFalse(StringFunctions.matches("abc", "a"));
	}

	@Test(expected=PatternSyntaxException.class)
	public void testMatchesInvalidRegex() {
		StringFunctions.matches("a", "(");
	}

	@Test
	public void testSplit() {
		assertArrayEquals(new String[] {"a","b"}, StringFunctions.split("a  b", null));
		assertArrayEquals(new String[] {"a","b"}, StringFunctions.split("a  b", ""));
		assertArrayEquals(new String[] {"a","","b",""}, StringFunctions.split("a,,b,", ","));
		assertArrayEquals(new String[] {"a","b"}, StringFunctions.split("a--b", "-"));
		assertArrayEquals(new String[] {"a","b","c"}, StringFunctions.split("a-b_c", "-_"));
		assertArrayEquals(new String[] {"a","","b"}, StringFunctions.split("a----b", "(--)"));
	}

	// ---- existing macro behaviour, tested through the Interpreter ----

	@Test
	public void testMacroResults() {
		assertMacro("ell", "return substring('hello', 1, 4);");
		assertMacro("llo", "return substring('hello', 2);");
		assertMacro("x3", "return 'x'+indexOf('hello', 'l', 3);");
		assertMacro("x65", "return 'x'+charCodeAt('A', 0);");
		assertMacro("x1", "return 'x'+startsWith('abc','a');");
		assertMacro("x0", "return 'x'+endsWith('abc','a');");
		assertMacro("x4", "a=split('a,,b,', ','); return 'x'+a.length;");
	}

	@Test
	public void testMacroDotSyntax() {
		assertMacro("heLLo", "s='hello'; t=s.replace('l','L'); return t;");
		assertMacro("el", "s='hello'; t=s.substring(1,3); return t;");
		assertMacro("x3", "s='hello'; n=s.indexOf('l',3); return 'x'+n;");
		assertMacro("x1", "s='hello'; n=s.matches('h.*'); return 'x'+n;");
	}

	/** Each string function must consume exactly its own arguments. */
	@Test
	public void testNextCommandStillRuns() {
		assertMacro("a-b|3", "return replace('a.b','.','-')+'|'+toString(1+2);");
		assertMacro("llo|4", "return substring('hello',2)+'|'+abs(-4);");
		assertMacro("2|3|7",
			"n=indexOf('hello','l'); m=indexOf('hello','l',3); k=maxOf(7,1); return ''+n+'|'+m+'|'+k;");
		assertMacro("2|b|9",
			"a=split('a b'); n=a.length; k=abs(-9); return ''+n+'|'+a[1]+'|'+k;");
		assertMacro("1|65|5",
			"n=matches('abc','a.*'); c=charCodeAt('A',0); k=round(4.6); return ''+n+'|'+c+'|'+k;");
	}

	@Test
	public void testMacroErrors() {
		assertMacroError("beginIndex>endIndex", "return substring('hello', 4, 2);");
		assertMacroError("Index (9) is outside of the 0-5 range", "return substring('hello', 0, 9);");
		assertMacroError("Index (5) is outside of the 0-4 range", "return 'x'+indexOf('hello', 'l', 5);");
		assertMacroError("Index (1) is outside of the 0-0 range", "return 'x'+charCodeAt('A', 1);");
		assertMacroError("java.util.regex.PatternSyntaxException: Unclosed group", "return replace('aa', '(x', 'y');");
		assertMacroError("java.util.regex.PatternSyntaxException: Unclosed group", "return 'x'+matches('a', '(');");
	}

	/** If errors are being ignored, the last invalid index is the one reported. */
	@Test
	public void testSubstringBothIndicesInvalid() {
		assertMacroError("Index (9) is outside of the 0-5 range", "return substring('hello', -1, 9);");
		assertMacroError("Index (7) is outside of the 0-5 range", "return substring('hello', 9, 7);");
		assertMacroError("Index (9) is outside of the 0-5 range", "s='hello'; t=s.substring(-1, 9); return t;");
	}

	private void assertMacro(String expected, String macro) {
		Interpreter interp = new Interpreter();
		interp.setIgnoreErrors(true); // no error dialogs
		String result = interp.run(macro, null);
		assertEquals(macro, null, interp.getErrorMessage());
		assertEquals(macro, expected, result);
	}

	private void assertMacroError(String expected, String macro) {
		Interpreter interp = new Interpreter();
		interp.setIgnoreErrors(true); // no error dialogs
		try {
			interp.run(macro, null);
		} catch (StringIndexOutOfBoundsException e) {
			// thrown after the error is recorded, because errors are being ignored
		}
		String message = interp.getErrorMessage();
		assertTrue(macro+" -> "+message, message!=null && message.startsWith(expected));
	}

}
