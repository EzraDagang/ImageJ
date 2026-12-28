package ij.macro;
import ij.util.Tools;
import java.util.ArrayList;
import java.util.List;

/** String operations used by the macro language. The methods take plain values
	and have no access to the Interpreter, so they can be tested without running
	a macro. Functions parses the macro arguments, calls these methods and
	reports any exceptions as macro errors. */
class StringFunctions {

	private StringFunctions() {
	}

	/** Returns the characters from 'beginIndex' to 'endIndex'-1.
		@throws StringIndexOutOfBoundsException if the range is not valid */
	static String substring(String s, int beginIndex, int endIndex) {
		List<String> errors = getSubstringErrors(s, beginIndex, endIndex);
		if (!errors.isEmpty())
			throw new StringIndexOutOfBoundsException(errors.get(0));
		return s.substring(beginIndex, endIndex);
	}

	/** Returns a message for each problem with a substring range, in the order
		they are checked, or an empty list if the range is valid. */
	static List<String> getSubstringErrors(String s, int beginIndex, int endIndex) {
		List<String> errors = new ArrayList<String>();
		if (beginIndex>endIndex)
			errors.add("beginIndex>endIndex");
		if (!isValidIndex(beginIndex, 0, s.length()))
			errors.add(getIndexError(beginIndex, 0, s.length()));
		if (!isValidIndex(endIndex, 0, s.length()))
			errors.add(getIndexError(endIndex, 0, s.length()));
		return errors;
	}

	/** Returns the index of the first occurrence of 's2' in 's1', or -1. */
	static int indexOf(String s1, String s2) {
		return s1.indexOf(s2);
	}

	/** Returns the index of the first occurrence of 's2' in 's1',
		starting the search at 'fromIndex', or -1.
		@throws StringIndexOutOfBoundsException if 'fromIndex' is not an index of 's1' */
	static int indexOf(String s1, String s2, int fromIndex) {
		checkIndex(fromIndex, 0, s1.length()-1);
		return s1.indexOf(s2, fromIndex);
	}

	static boolean startsWith(String s, String prefix) {
		return s.startsWith(prefix);
	}

	static boolean endsWith(String s, String suffix) {
		return s.endsWith(suffix);
	}

	/** Returns the character code (0-65535) at 'index'.
		@throws StringIndexOutOfBoundsException if 'index' is not an index of 's' */
	static int charCodeAt(String s, int index) {
		checkIndex(index, 0, s.length()-1);
		return s.charAt(index);
	}

	/** Replaces all occurrences of 'target' in 's'. A 'target' with one character
		is literal text. Anything else is a regular expression.
		@throws RuntimeException if the regular expression or replacement is not valid */
	static String replace(String s, String target, String replacement) {
		if (target.length()!=1)
			return s.replaceAll(target, replacement);
		char targetChar = target.charAt(0);
		StringBuilder sb = new StringBuilder(s.length());
		for (int i=0; i<s.length(); i++) {
			char c = s.charAt(i);
			if (c==targetChar)
				sb.append(replacement);
			else
				sb.append(c);
		}
		return sb.toString();
	}

	/** Returns 'true' if all of 's' matches the regular expression.
		@throws java.util.regex.PatternSyntaxException if the expression is not valid */
	static boolean matches(String s, String regex) {
		return s.matches(regex);
	}

	/** Splits 's' into substrings. Whitespace is the delimiter if 'delimiters' is
		null or empty. Empty substrings are kept if 'delimiters' is "," or ";", or is
		a regular expression in parentheses. Otherwise, each character in 'delimiters'
		is a delimiter and empty substrings are discarded. */
	static String[] split(String s, String delimiters) {
		if (delimiters==null || delimiters.equals(""))
			return Tools.split(s);
		if (s.length()>0) {
			if (delimiters.equals(",") || delimiters.equals(";"))
				return s.split(delimiters, -1);
			if (delimiters.length()>=3 && delimiters.startsWith("(") && delimiters.endsWith(")"))
				return s.split(delimiters.substring(1,delimiters.length()-1), -1);
		}
		return Tools.split(s, delimiters);
	}

	private static void checkIndex(int index, int lower, int upper) {
		if (!isValidIndex(index, lower, upper))
			throw new StringIndexOutOfBoundsException(getIndexError(index, lower, upper));
	}

	private static boolean isValidIndex(int index, int lower, int upper) {
		return index>=lower && index<=upper;
	}

	private static String getIndexError(int index, int lower, int upper) {
		return "Index ("+index+") is outside of the "+lower+"-"+upper+" range";
	}

}
