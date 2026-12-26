---
title: Strings, Text and Regular Expressions
pdf: Java Guide - 02 Strings and Text.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Strings, Text and Regular Expressions

This chapter is about text in Java: how `String` objects behave, which methods they offer, how text is built,
formatted, encoded and parsed, and how regular expressions find patterns in it.

**In this chapter:**

- Immutability and the string pool
- Comparing strings
- Concatenation and `null`
- Characters, indexes and substrings
- Whitespace, replacing and joining
- Splitting strings
- `StringBuilder` and `StringBuffer`
- Text blocks
- Formatting text
- Unicode and encodings
- Case conversion, `Locale` and sorting
- Parsing numbers and other values
- Regular expression patterns
- `Pattern`, `Matcher`, groups and replacing

## 1. Immutability and the string pool

### A String never changes

A `String` object is immutable: its characters can't change after it is created. Methods such as `toUpperCase`,
`replace`, `strip` and `concat` don't modify the string. They return a result, and the original stays the same.
Calling such a method without using its return value has no effect.

```java
String city = "belgrade";
city.toUpperCase();
System.out.println(city);
city = city.toUpperCase();
System.out.println(city);
```
```output
belgrade
BELGRADE
```

The second assignment doesn't change the object `"belgrade"`. It makes the variable `city` refer to another
`String` object. Any other variable that refers to the old object still sees the old text.

Immutability has practical advantages. A `String` can be shared between threads without synchronization. It is a
safe key in a `HashMap`, because its hash code can't change. A `String` that was checked, for example a file name,
can't be modified between the check and its use.

`String` is a `final` class, so it can't be extended. The class isn't a primitive type, although it has its own
literals and the `+` operator. The length of a `String` is an `int`, so a string can't have more than
`Integer.MAX_VALUE` `char` values.

### The string pool

String literals are stored in the *string pool*. Equal literals always refer to the same `String` object, even if
they are in different classes. A constant expression such as `"Ja" + "va"` is computed by the compiler and also
comes from the pool.

A `String` that is created at run time is a different object, even if the text is equal. This is true for
`new String("Java")`, for the results of `substring` or `toLowerCase` that differ from the original, and for
concatenations with a variable that isn't constant.

```java
String a = "Java";
String b = "Ja" + "va";
String c = new String("Java");
String part = "Ja";
String d = part + "va";
System.out.println(a == b);
System.out.println(a == c);
System.out.println(a == d);
System.out.println(a.equals(c) && a.equals(d));
```
```output
true
false
false
true
```

If the variable `part` were declared `final`, then `part + "va"` would be a constant expression, and `a == d` would
be `true`. A `final` variable counts as a constant only if it is initialized with a constant expression.

### intern

The method `intern()` returns the string from the pool that has the same text. If the pool has none yet, the string
is added. For two strings `s` and `t`, `s.intern() == t.intern()` is `true` exactly when `s.equals(t)` is `true`.
`new String("Java").intern() == "Java"` is therefore `true`.

`new String("Java")` is almost never useful. It creates a second object with the same text, while the literal is
already in the pool. In HotSpot, the pool is a hash table that refers to strings on the normal heap, and interned
strings that nobody uses can be garbage collected.

## 2. Comparing strings

### equals and ==

The operator `==` compares two references and tells whether both are the same object. `equals` compares the text,
character by character, and is case-sensitive. Text should always be compared with `equals`. The operator `==`
often seems to work in tests, because the literals in a test come from the pool, and fails with text from a file or
from user input.

`"yes".equals(answer)` returns `false` if `answer` is `null`. `answer.equals("yes")` throws a
`NullPointerException` in that case. If both values may be `null`, `Objects.equals(a, b)` is the safe choice. It
returns `true` for two `null` values.

`equals` returns `false` for an object of another class, even if it contains the same characters. A `StringBuilder`
is never equal to a `String`. The method `contentEquals` compares a `String` with any `CharSequence`:

```java
StringBuilder builder = new StringBuilder("ok");
System.out.println("ok".equals(builder));
System.out.println("ok".contentEquals(builder));
System.out.println("ok".equals(builder.toString()));
System.out.println("OK".equalsIgnoreCase("ok"));
System.out.println("OK".equalsIgnoreCase(null));
```
```output
false
true
true
true
false
```

### compareTo

`compareTo` returns a negative number, zero or a positive number if the string comes before, is equal to, or comes
after the argument. It compares the `char` values and not the alphabet of a language. All capital letters A to Z
come before the small letters, so `"Zebra"` comes before `"apple"`.

If two strings differ at some index, `compareTo` returns the difference of the two `char` values at the first such
index. If one string is the beginning of the other, it returns the difference of the lengths. Code should only test
the sign of the result, not for the values 1 and -1.

```java
System.out.println("apple".compareTo("apricot"));
System.out.println("app".compareTo("apple"));
System.out.println("Zebra".compareTo("apple") < 0);
System.out.println("10".compareTo("9") < 0);
```
```output
-2
-2
true
true
```

The last line shows a typical problem with numbers in text form: `"10"` comes before `"9"`, because the character
`1` comes before `9`. Numbers have to be parsed before they are compared.

`compareToIgnoreCase` and the comparator `String.CASE_INSENSITIVE_ORDER` ignore upper and lower case.
`compareTo(null)` throws a `NullPointerException`, while `equals(null)` returns `false`.

### hashCode of a String

The hash code of a `String` is defined by the documentation: `s[0]*31^(n-1) + s[1]*31^(n-2) + ... + s[n-1]`,
computed with `int` overflow. It is the same in every JVM. Equal strings have equal hash codes, but different
strings can share one: `"Aa"` and `"BB"` both have the hash code 2112. The empty string has the hash code 0.

## 3. Concatenation and null

### The + operator

If one operand of `+` is a `String`, Java converts the other one to text and joins them. The operator works from
left to right, so numbers before the first string are added as numbers.

```java
System.out.println(1 + 2 + " items");
System.out.println("items: " + 1 + 2);
System.out.println("items: " + (1 + 2));
System.out.println('a' + 'b' + "c");
System.out.println("c" + 'a' + 'b');
```
```output
3 items
items: 12
items: 3
195c
cab
```

The expression `'a' + 'b' + "c"` gives `195c`, because two `char` values are added as numbers, 97 + 98, before the
string appears. An empty string at the start, `"" + 'a' + 'b'`, gives `ab`.

The multiplication and division operators bind stronger than `+`, so `"x" + 2 * 3` is `x6`. The minus operator
isn't defined for strings: `"total: " + 5 - 2` doesn't compile, because Java reads it as `("total: " + 5) - 2`.

### null in text

Concatenation with a `null` reference doesn't throw. The text `null` with four letters is used. The method `concat`
behaves differently: `"a".concat(null)` throws a `NullPointerException`.

```java
String name = null;
String text = "Hello " + name;
System.out.println(text);
System.out.println(text.length());
name += "!";
System.out.println(name);
```
```output
Hello null
10
null!
```

An object in a concatenation is converted with its `toString` method. `String.valueOf(object)` does the same and
returns the text `null` for a `null` reference, while `object.toString()` throws a `NullPointerException`.
`Objects.toString(object, "none")` returns a default text for `null`.

An empty string `""` and `null` are different things. `""` is an object with the length 0, and all methods work on
it. `null` is the absence of an object, and every method call on it throws a `NullPointerException`.

### Concatenation in loops

A single expression with several `+` operators is efficient, because the compiler creates code that builds the
result in one step. A loop with `result += part` is different: each pass creates a new `String` and copies all the
characters so far. For `n` parts the number of copied characters grows with the square of `n`. A `StringBuilder`
outside the loop avoids this.

## 4. Characters, indexes and substrings

### length and charAt

The indexes of a `String` go from 0 to `length() - 1`. `charAt(i)` returns the `char` at an index and throws a
`StringIndexOutOfBoundsException` for a negative index or an index of `length()` or more. `length()` is a method
and needs parentheses, while the `length` of an array is a field.

A `String` can't be used in an enhanced `for` loop directly. `for (char c : text.toCharArray())` works, and it
loops over a copy of the characters. Changes to the array returned by `toCharArray` don't affect the string.
`text.chars()` returns an `IntStream`, so its elements are numbers and not `char` values.

### substring

`substring(begin, end)` returns the characters from `begin` to `end - 1`. The end index is exclusive, so the length
of the result is `end - begin`. `substring(begin)` goes to the end of the string.

```java
String word = "keyboard";
System.out.println(word.substring(3));
System.out.println(word.substring(0, 3));
System.out.println(word.substring(3, 4));
System.out.println("[" + word.substring(8) + "]");
```
```output
board
key
b
[]
```

`substring(8)` on a string with 8 characters is allowed and returns an empty string, because the begin index may be
equal to the length. `charAt(8)` would throw. An index above the length, a negative index, or an end index before
the begin index throws a `StringIndexOutOfBoundsException`. This example throws, because the end index 3 is above
the length 2:

```java throws
String code = "AB";
System.out.println(code.substring(0, 3));
```

Java doesn't shorten the range automatically. `code.substring(0, Math.min(3, code.length()))` returns at most three
characters and never throws for a string that isn't `null`.

### Searching

`indexOf` returns the index of the first match, `lastIndexOf` of the last one, and both return -1 if nothing is
found. A second argument of `indexOf` sets where the search starts. An index outside the string isn't an error
there: a negative one counts as 0, and one that is too large gives -1.

| Call on `"banana"` | Result |
|---|---|
| `indexOf("an")` | 1 |
| `indexOf("an", 2)` | 3 |
| `lastIndexOf('a')` | 5 |
| `indexOf('x')` | -1 |
| `indexOf("")` | 0 |
| `contains("nan")` | `true` |
| `startsWith("nan", 2)` | `true` |
| `endsWith("")` | `true` |

`contains`, `startsWith` and `endsWith` are case-sensitive, and none of them accepts a regular expression.
`contains` needs a `CharSequence`, so `text.contains('a')` with a `char` doesn't compile. `text.indexOf('a')` does.

> Common mistake: testing `text.indexOf("x") > 0`. A match at the very beginning has the index 0 and is missed. The
> right test is `>= 0`, or simply `contains`.

A typical use of an index is cutting a file name. For `String file = "report.2024.pdf"`, the call
`file.substring(file.lastIndexOf('.') + 1)` returns `pdf`. For a name without a dot, `lastIndexOf` returns -1, and
the same expression returns the whole name.

## 5. Whitespace, replacing and joining

### isEmpty and isBlank

`isEmpty()` is `true` only for a string of length 0. `isBlank()`, available since Java 11, is also `true` if the
string contains only whitespace such as spaces, tabs or line breaks. `"  ".isEmpty()` is `false`, and
`"  ".isBlank()` is `true`. Both methods throw a `NullPointerException` when they are called on `null`.

### strip and trim

`trim()` removes all characters with a code up to 32 (the space) from both ends. That includes tabs, line breaks
and control characters. `strip()`, available since Java 11, removes characters for which `Character.isWhitespace`
is `true`, so it also knows Unicode spaces such as the em space `\u2003`. `stripLeading()` and `stripTrailing()`
work on one end only.

```java
String text = "\u2003 data \u2003";
System.out.println(text.length());
System.out.println(text.trim().length());
System.out.println(text.strip().length());
System.out.println("\u00A0data".strip().length());
System.out.println("a  b ".strip());
```
```output
8
8
4
5
a  b
```

The em space isn't removed by `trim`, because its code is larger than 32. The no-break space `\u00A0`, which is
common in text copied from web pages, is removed by neither method, because `Character.isWhitespace` is `false` for
it. Neither method changes whitespace inside the text.

### replace

`replace` replaces *all* occurrences and takes plain text or two `char` values. `replaceAll` also replaces all
occurrences, but its first argument is a regular expression. `replaceFirst` takes a regular expression too and
replaces only the first match. The word "All" in the name is therefore not the difference between `replace` and
`replaceAll`.

```java
String ip = "10.0.0.1";
System.out.println(ip.replace(".", "-"));
System.out.println(ip.replaceAll(".", "-"));
System.out.println(ip.replaceAll("\\.", "-"));
System.out.println(ip.replaceFirst("0", "x"));
System.out.println("aaa".replace("aa", "b"));
```
```output
10-0-0-1
--------
10-0-0-1
1x.0.0.1
ba
```

In a regular expression the dot means "any character", so `replaceAll(".", "-")` replaces everything. The call
`"aaa".replace("aa", "b")` works from left to right and gives `ba` and not `ab`.

`replace` can remove text with an empty replacement: `"1 000".replace(" ", "")` is `1000`. There is no variant with
a `char` that deletes, because an empty `char` literal doesn't exist.

### join, repeat and lines

`String.join(separator, parts)` puts a separator between the parts, but not before the first or after the last. It
takes single values or an `Iterable` such as a `List<String>`. A `null` element becomes the text `null`.
`String.join(",", List.of())` returns an empty string.

`repeat(n)` returns the text `n` times. `repeat(0)` gives an empty string, and a negative number throws an
`IllegalArgumentException`. `lines()` returns a `Stream<String>` with the lines of the text without their line
ends. It recognizes `\n`, `\r` and `\r\n`. Both methods exist since Java 11.

```java
System.out.println(String.join("/", "2024", "05", "01"));
System.out.println(String.join(", ", List.of("one")));
System.out.println("ab".repeat(3));
System.out.println("a\nb\r\n\nc\n".lines().toList());
```
```output
2024/05/01
one
ababab
[a, b, , c]
```

The empty line in the middle is part of the result of `lines()`, but the final line end doesn't add an empty last
line. `"".lines().count()` is 0.

## 6. Splitting strings

### split uses a regular expression

The argument of `split` is a regular expression, and special characters need an escape. `"a.b".split(".")` returns
an empty array, because every character is a separator and only empty parts are left. `split("\\.")` or
`split(Pattern.quote("."))` splits at the dot. The pipe character is another trap: `split("|")` splits between all
characters, because the pattern means "nothing or nothing".

```java
System.out.println("a.b".split(".").length);
System.out.println(Arrays.toString("a.b".split("\\.")));
System.out.println(Arrays.toString("a|b".split("|")));
System.out.println(Arrays.toString("a, b;c".split("[,;]\\s*")));
```
```output
0
[a, b]
[a, |, b]
[a, b, c]
```

### Empty parts

`split` with one argument removes empty strings at the end of the result, but not at the beginning or in the
middle. For a line of a CSV file, this means that the number of parts depends on how many of the last fields are
empty. A negative limit keeps all the empty parts.

```java
System.out.println(Arrays.toString(",a,,b,,".split(",")));
System.out.println(",a,,b,,".split(",").length);
System.out.println(",a,,b,,".split(",", -1).length);
System.out.println("".split(",").length);
System.out.println(",".split(",").length);
```
```output
[, a, , b]
4
6
1
0
```

Splitting an empty string returns an array with one element, the empty string itself. When no separator is found,
`split` always returns the whole input as one element. Splitting `","` returns an empty array, because both parts
are empty and are removed.

### The limit

A positive limit `n` gives at most `n` parts, and the last part contains the rest of the text with all further
separators. This is useful for `key=value` lines whose value may contain the separator: `"url=a=b".split("=", 2)`
returns `url` and `a=b`. A limit of 0 is the same as no limit.

Splitting at whitespace with `split("\\s+")` gives an empty first part if the text starts with a space.
`"  a b".split("\\s+")` has three elements: an empty string, `a` and `b`. Calling `strip()` before `split` avoids
the empty part. Java 21 added `splitWithDelimiters`, which also returns the separators themselves.

`split` isn't enough for real CSV files, because a quoted field may contain a comma. A CSV library handles that.
The old class `StringTokenizer` never returns empty tokens and doesn't use regular expressions. Its documentation
recommends `split` for new code.

## 7. StringBuilder and StringBuffer

### Building text step by step

A `StringBuilder` is a mutable sequence of characters. Its methods `append`, `insert`, `delete`, `replace` and
`reverse` change the object itself and return the same object, so calls can be chained. `toString()` creates a
`String` with the current text.

```java
StringBuilder sb = new StringBuilder("java");
sb.append(' ').append(21).append(true);
System.out.println(sb);
sb.insert(0, "> ").delete(9, 13);
System.out.println(sb);
sb.setCharAt(2, 'J');
sb.deleteCharAt(0).replace(0, 1, "*");
System.out.println(sb);
System.out.println(new StringBuilder("abc").reverse());
```
```output
java 21true
> java 21
*Java 21
cba
```

The end index of `delete(start, end)` and `replace(start, end, text)` is exclusive. An end index beyond the length
is allowed in both methods and means "to the end". A start index beyond the length throws a
`StringIndexOutOfBoundsException`, and so does `deleteCharAt` with an index equal to the length.

### Length and capacity

The *length* of a `StringBuilder` is the number of characters it contains. The *capacity* is the number of
characters that fit before a larger internal array is needed. `new StringBuilder()` has the length 0 and the
capacity 16. `new StringBuilder("abc")` has the capacity 19, the text plus 16. The capacity grows automatically.

`new StringBuilder(100)` sets the capacity and doesn't write the number 100. `new StringBuilder('a')` is a trap:
the `char` is converted to an `int`, so the result is an empty builder with the capacity 97.

`setLength(0)` empties a `StringBuilder`, so that it can be used again. `setLength` with a larger number fills the
new places with the character `\u0000`. A common use is removing the last separator after a loop:
`sb.setLength(sb.length() - 2)`. For an empty builder this throws, because the length would be negative.

### Equality and null

`StringBuilder` doesn't override `equals` and `hashCode`. Two builders with the same text aren't equal, and a
`StringBuilder` is a poor key for a map. The contents can be compared with `a.toString().equals(b.toString())` or,
since Java 11, with `a.compareTo(b) == 0`.

`append` with a `null` reference adds the text `null` and doesn't throw. The constructor `new StringBuilder(text)`
throws a `NullPointerException` if `text` is `null`.

### StringBuilder or StringBuffer

`StringBuffer` has the same methods as `StringBuilder`, but they are synchronized. `StringBuilder` exists since
Java 5 and is the normal choice, because a builder is almost always used by one thread. The synchronization of
`StringBuffer` protects single calls only. Two `append` calls that belong together can still be separated by a call
from another thread.

| Property | `String` | `StringBuilder` | `StringBuffer` |
|---|---|---|---|
| Can change | no | yes | yes |
| Safe for several threads | yes, immutable | no | single calls are synchronized |
| `equals` compares text | yes | no | no |

> Common mistake: calling `sb.append(a + ", " + b)` in a loop. The inner `+` creates a temporary `String` for each
> pass. `sb.append(a).append(", ").append(b)` writes directly into the builder.

## 8. Text blocks

### Syntax

A text block is a `String` literal over several lines, a standard feature since Java 15. It starts with three
double quotes, and the text begins on the next line. Text on the same line as the opening quotes is a compile
error. This declaration doesn't compile:

```java error
String text = """Hello
		World""";
```

A text block has the type `String` and supports all `String` methods. It isn't a template: the name of a variable
inside it stays ordinary text. `formatted` can fill in values. Double quotes inside need no backslash. Only three
quotes in a row must be escaped, as `\"""`.

```java
String json = """
		{
		  "name": "%s",
		  "age": %d
		}""".formatted("Ada", 36);
System.out.println(json);
```
```output
{
  "name": "Ada",
  "age": 36
}
```

### Indentation

The compiler removes the *incidental* indentation of a text block: the whitespace that all its lines have in common
at the beginning. The line with the closing quotes counts too. Blank lines don't count. Moving the closing quotes
to the left keeps more indentation in the text.

```java
String flush = """
        one
          two
        """;
String indented = """
        one
          two
    """;
System.out.print(flush);
System.out.print(indented);
```
```output
one
  two
    one
      two
```

In the variable `flush` the closing quotes stand below the text, so all the common indentation is removed. In
`indented` they stand four spaces further to the left, so four spaces stay in front of each line.

### Line ends and trailing spaces

A text block ends with a line break if the closing quotes stand on their own line. If they stand directly after the
last character, there is no final line break. The line ends inside a text block are always `\n`, even if the source
file uses `\r\n` from Windows.

Spaces and tabs at the end of each line are removed. The escape `\s` stands for a space and also protects the
spaces before it. A backslash at the end of a line joins it with the next one, so a long sentence can be spread
over several source lines.

```java
String text = """
		This is one \
		single line.
		dots  \s
		end""";
System.out.println(text.lines().count());
System.out.println(text.lines().map(String::length).toList());
```
```output
3
[24, 7, 3]
```

The first line has 24 characters, because two source lines are joined. The second line has 7: four letters, two
spaces and the space from `\s`. Without `\s`, the two spaces after `dots` would be removed.

Escapes such as `\n` and `\t` work in text blocks and are translated after the indentation is removed. For that
reason a `\t` written as an escape is never treated as indentation. A regular expression in a text block still
needs double backslashes, because `\d` isn't a valid escape.

## 9. Formatting text

### Format specifiers

`String.format(pattern, values...)` returns a new string, `"...".formatted(values...)` (since Java 15) does the
same with the pattern first, and `System.out.printf` prints directly. A specifier has the form
`%[index$][flags][width][.precision]conversion`.

| Specifier | Meaning | Example and result |
|---|---|---|
| `%s` | any value as text | `%s` with `null` gives `null` |
| `%d` | whole number | `%05d` with 42 gives `00042` |
| `%f` | decimal number, 6 places by default | `%.2f` with 3.14159 gives `3.14` |
| `%,d` | with grouping separators | 1234567 gives `1,234,567` in the US locale |
| `%x` | hexadecimal | 255 gives `ff`, and `%X` gives `FF` |
| `%b` | `boolean` | `true` for every value that isn't `false` or `null` |
| `%c` | character | 65 gives `A` |
| `%n` | line separator of the platform | takes no value |
| `%%` | a percent sign | takes no value |

The width is a minimum, so longer values are never cut. A minus sign aligns to the left. For `%s`, the precision is
a maximum number of characters: `%.3s` with `January` gives `Jan`. An index such as `%1$s` selects a value by its
position, starting at 1, and allows using it twice.

```java
System.out.println(String.format("[%8s][%-8s][%.3s]", "June", "June", "June"));
System.out.println(String.format("[%8.2f][%+d][%08.3f]", 3.14159, 7, 2.5));
System.out.println(String.format("%2$s-%1$s-%2$s", "a", "b"));
System.out.println("%d%% of %s".formatted(50, "all"));
```
```output
[    June][June    ][Jun]
[    3.14][+7][0002.500]
b-a-b
50% of all
```

### Format errors

The compiler doesn't check format strings, so mistakes appear at run time. `%d` with a `double` throws an
`IllegalFormatConversionException`, and `%f` with an `int` throws the same exception, because no conversion is
done. Too few values throw a `MissingFormatArgumentException`. Too many values are ignored without an error. All
these exceptions extend `IllegalArgumentException`. This example throws:

```java throws
int count = 3;
System.out.println(String.format("%.1f items", count));
```

### Locale and rounding

`String.format` without a `Locale` uses the default locale of the JVM for `%f` and `%,d`. The same program can
print `1.5` on one computer and `1,5` on another. Text that a program has to read later should be formatted with a
fixed locale: `String.format(Locale.ROOT, "%.2f", value)`. The method `formatted` has no variant with a `Locale`.

`String.format` rounds ties away from zero (`RoundingMode.HALF_UP`), so `%.0f` turns 2.5 into 3 and -2.5 into -3.
The class `DecimalFormat` rounds ties to the even neighbour by default (`RoundingMode.HALF_EVEN`). `Math.round`
differs from both: it turns -2.5 into -2.

```java
System.out.println(String.format(Locale.GERMANY, "%,.2f", 1234.5));
System.out.println(String.format(Locale.US, "%,.2f", 1234.5));
System.out.println(String.format(Locale.US, "%.0f %.0f", 2.5, -2.5));
var symbols = DecimalFormatSymbols.getInstance(Locale.US);
System.out.println(new DecimalFormat("0", symbols).format(2.5));
System.out.println(new DecimalFormat("#,##0.00", symbols).format(1234.5));
```
```output
1.234,50
1,234.50
3 -3
2
1,234.50
```

In a `DecimalFormat` pattern, `0` is a digit that is always shown and `#` a digit that is left out if it isn't
needed. `DecimalFormat` objects aren't safe for use by several threads at the same time.

## 10. Unicode and encodings

### char, code unit and code point

Unicode gives every character a number, its *code point*, from U+0000 to U+10FFFF. A Java `char` has only 16 bits,
so it can't hold code points above U+FFFF. A `String` stores them as two `char` values, a *surrogate pair*. Most
emoji and some rare Chinese characters need a surrogate pair.

`length()` counts `char` values and not characters as a reader sees them. The emoji "grinning face" with the code
point U+1F600 has the length 2. `codePointCount` counts code points, and `codePoints()` returns them as an
`IntStream`.

```java
String s = "Hi\uD83D\uDE00";
System.out.println(s.length());
System.out.println(s.codePointCount(0, s.length()));
System.out.println(Integer.toHexString(s.codePointAt(2)));
System.out.println(Character.isSurrogate(s.charAt(2)));
System.out.println(s.equals("Hi" + Character.toString(0x1F600)));
```
```output
4
3
1f600
true
true
```

`substring` and `charAt` can cut a surrogate pair in half and leave an invalid character.
`s.offsetByCodePoints(0, n)` returns the index after the first `n` code points and gives a safe place for a cut.
`StringBuilder.reverse` treats surrogate pairs as one character, so it doesn't damage emoji that consist of one
code point.

### One visible character, several code points

A visible character can consist of several code points. The letter é exists as one code point, U+00E9, and also as
`e` followed by the combining accent U+0301. Both look the same on the screen, but `equals` returns `false`.
`java.text.Normalizer` brings text to a common form before it is compared.

```java
String one = "\u00E9";
String two = "e\u0301";
System.out.println(one.length() + " " + two.length() + " " + one.equals(two));
String normalized = Normalizer.normalize(two, Normalizer.Form.NFC);
System.out.println(one.equals(normalized));
```
```output
1 2 false
true
```

The form `NFC` combines a letter and its accent into one code point where one exists. The form `NFD` does the
opposite and separates them.

### From text to bytes

An encoding (a `Charset`) defines how characters become bytes. `getBytes(StandardCharsets.UTF_8)` encodes a
`String`, and `new String(bytes, StandardCharsets.UTF_8)` decodes it. UTF-8 uses 1 byte for ASCII characters, 2
bytes for letters such as é, 3 bytes for the euro sign, and 4 bytes for code points above U+FFFF.

```java
System.out.println("e".getBytes(StandardCharsets.UTF_8).length);
System.out.println("\u00E9".getBytes(StandardCharsets.UTF_8).length);
System.out.println("\u20AC".getBytes(StandardCharsets.UTF_8).length);
System.out.println("\uD83D\uDE00".getBytes(StandardCharsets.UTF_8).length);
byte[] ascii = "\u00E9".getBytes(StandardCharsets.US_ASCII);
System.out.println(new String(ascii, StandardCharsets.US_ASCII));
```
```output
1
2
3
4
?
```

`getBytes` throws no exception for a character that the encoding doesn't know. It writes a replacement, usually a
question mark, and the original character is lost. Decoding with the wrong charset also throws nothing: the UTF-8
bytes of é, read as ISO-8859-1, become the two characters Ã and ©.

`getBytes()` without an argument uses the default charset. Since Java 18 this is UTF-8 on every platform unless it
is changed with the system property `file.encoding`. Before Java 18 it depended on the operating system, which made
programs behave differently on Windows and Linux.

The constants in `StandardCharsets` cover the six charsets that every Java platform supports, among them `UTF_8`,
`UTF_16`, `US_ASCII` and `ISO_8859_1`. `getBytes("UTF-8")` with a charset name declares the checked
`UnsupportedEncodingException`, and the variant with a `Charset` object doesn't.

`StandardCharsets.UTF_16` writes a byte order mark when it encodes: `"A".getBytes(StandardCharsets.UTF_16)` has 4
bytes. With `UTF_16BE` or `UTF_16LE` there is no mark, and the result has 2 bytes.

## 11. Case conversion, Locale and sorting

### Case conversion depends on the language

`toLowerCase()` and `toUpperCase()` without an argument use the default locale of the JVM. In Turkish, the lower
case of `I` is `ı` without a dot, and the upper case of `i` is `İ` with a dot. A program that converts a keyword
such as `TITLE` to lower case gets a different text on a computer with a Turkish locale.

```java
Locale turkish = Locale.of("tr");
System.out.println("TITLE".toLowerCase(Locale.ROOT).equals("title"));
System.out.println("TITLE".toLowerCase(turkish).equals("title"));
System.out.println((int) "I".toLowerCase(turkish).charAt(0));
System.out.println("Straße".toUpperCase(Locale.ROOT));
System.out.println("Straße".equalsIgnoreCase("STRASSE"));
```
```output
true
false
305
STRASSE
false
```

For technical text such as keys, commands, file extensions and protocol names, `toLowerCase(Locale.ROOT)` is the
right call. The default locale is right only for text that is shown to the user.

Case conversion can change the length of a text: the German `ß` becomes `SS`, so `"Straße"` with 6 characters
becomes `"STRASSE"` with 7. `equalsIgnoreCase` compares single characters without a locale, so it doesn't treat `ß`
and `SS` as equal.

### Locale objects

A `Locale` stands for a language and optionally a country. `Locale.of("de", "AT")` (since Java 19) and
`Locale.forLanguageTag("de-AT")` both create Austrian German. The older constructors `new Locale(...)` are
deprecated since Java 19. `Locale.getDefault()` returns the default locale, and `Locale.ROOT` is a neutral locale
without a language.

### Sorting words for people

`compareTo` sorts by character codes, so capital letters come first and letters such as `ä` come after `z`. A
`java.text.Collator` sorts by the rules of a language. It implements `Comparator<Object>` and can be passed to
`sort`.

```java
List<String> words = new ArrayList<>(List.of("Zebra", "äpfel", "Banane", "apfel"));
Collections.sort(words);
System.out.println(words);
words.sort(String.CASE_INSENSITIVE_ORDER);
System.out.println(words);
words.sort(Collator.getInstance(Locale.GERMAN));
System.out.println(words);
```
```output
[Banane, Zebra, apfel, äpfel]
[apfel, Banane, Zebra, äpfel]
[apfel, äpfel, Banane, Zebra]
```

`String.CASE_INSENSITIVE_ORDER` fixes the order of capital and small letters, but `äpfel` still comes last. Only
the `Collator` puts it next to `apfel`.

## 12. Parsing numbers and other values

### Whole numbers

`Integer.parseInt(text)` returns an `int`, and `Integer.valueOf(text)` returns an `Integer`. Both accept digits
with an optional `+` or `-` in front and nothing else. Spaces, a decimal point, grouping separators, underscores,
the suffix `L` and an empty string all throw a `NumberFormatException`. So does a number that is too large for an
`int`. The next example throws because of the space:

```java throws
int amount = Integer.parseInt("42 ");
System.out.println(amount);
```

`NumberFormatException` is an unchecked exception and a subclass of `IllegalArgumentException`.
`Integer.parseInt(null)` also throws a `NumberFormatException` and not a `NullPointerException`. User input should
be stripped before it is parsed: `Integer.parseInt(input.strip())`.

A second argument gives the number system: `Integer.parseInt("ff", 16)` is 255 and `Integer.parseInt("101", 2)` is 5.
A leading zero has no special meaning for `parseInt`, so `"010"` is 10. `Integer.decode` understands the prefixes
`0x` and `#` for hexadecimal and `0` for octal numbers, but not `0b`.

```java
System.out.println(Integer.parseInt("+7") + Integer.parseInt("-10"));
System.out.println(Integer.parseInt("010"));
System.out.println(Integer.decode("010"));
System.out.println(Integer.decode("0xFF"));
System.out.println(Integer.toString(255, 16) + " " + Integer.toBinaryString(5));
```
```output
-3
10
8
255
ff 101
```

### Decimal numbers and booleans

`Double.parseDouble` is more tolerant than `parseInt`. It ignores whitespace at both ends and accepts an exponent,
`NaN`, `Infinity` and the suffixes `d` and `f`. The decimal separator is always a point, whatever the default
locale is, so `"1,5"` throws a `NumberFormatException`. `Double.parseDouble(null)` throws a `NullPointerException`,
unlike `Integer.parseInt(null)`.

`new BigDecimal(text)` doesn't accept whitespace: `new BigDecimal(" 1.5")` throws a `NumberFormatException`, while
`Double.parseDouble(" 1.5")` returns 1.5.

`Boolean.parseBoolean` never throws. It returns `true` only for the text `true` in any mix of upper and lower case,
and `false` for everything else, including `"yes"`, `"1"` and `null`. A typing error in a configuration file
therefore silently means `false`.

### Numbers in the format of a country

`NumberFormat.getInstance(locale)` reads numbers with the separators of a locale. Its method `parse` declares the
checked `ParseException`, and it stops at the first character that doesn't fit instead of failing. The text
`"12abc"` gives 12, which can hide wrong input. An exception is thrown only if the text doesn't start with a
number.

```java
NumberFormat german = NumberFormat.getInstance(Locale.GERMANY);
System.out.println(german.parse("1.234,5"));
System.out.println(german.parse("12abc"));
ParsePosition position = new ParsePosition(0);
german.parse("12abc", position);
System.out.println(position.getIndex());
```
```output
1234.5
12
2
```

A strict check compares `position.getIndex()` with the length of the text after parsing. If the two values differ,
the text contains something after the number.

### Testing single characters

`Character.isDigit`, `isLetter`, `isLetterOrDigit`, `isUpperCase` and `isWhitespace` test one `char`, or one code
point as an `int`. They use the Unicode tables, so `isLetter('é')` is `true`, and `isDigit` is also `true` for the
digits of other scripts, such as Arabic-Indic digits. `Character.getNumericValue('7')` returns 7, but for the
letter `'a'` it returns 10, so it isn't a test for digits.

## 13. Regular expression patterns

### Basic building blocks

A regular expression describes a set of texts. In Java it is written as a `String`, so each backslash of the
expression has to be doubled in the source code: the expression `\d+` is written `"\\d+"`. To find one real
backslash, the source code needs four: `"\\\\"`. A string literal `"\d"` doesn't compile.

| Element | Matches |
|---|---|
| `.` | any character except line ends |
| `\d` `\w` `\s` | a digit, a word character (letter, digit, `_`), a whitespace character |
| `\D` `\W` `\S` | the opposite of the small letter |
| `[abc]` `[a-z]` `[^0-9]` | one character of a set, of a range, or not of the set |
| `^` `$` | the beginning and the end of the input (without `MULTILINE`) |
| `\b` | a word boundary, which has no length |
| `x*` `x+` `x?` | zero or more, one or more, zero or one `x` |
| `x{3}` `x{2,4}` `x{2,}` | exactly 3, 2 to 4, at least 2 `x` |

By default, `\d` and `\w` in Java match only ASCII digits and letters, so `"é".matches("\\w")` is `false`. Since
Java 19, `\b` uses the same ASCII definition of a word character. The class `\p{L}` matches a letter of any
language, and the flag `Pattern.UNICODE_CHARACTER_CLASS` makes `\w` and `\d` follow Unicode.

The characters `. * + ? ( ) [ { \ ^ $ |` have a special meaning and need a backslash to stand for themselves.
`Pattern.quote(text)` turns any text into an expression that matches exactly this text. It is needed when a user
types the search text. Inside square brackets, most special characters are ordinary: `[.+]` matches a dot or a plus
sign.

The anchor `$` also matches before a line end at the very end of the input.
`Pattern.compile("^a$").matcher("a\n").find()` is `true`, while `"a\n".matches("a")` is `false`. The anchor `\z`
matches only at the real end.

The pipe `|` separates alternatives and has the lowest precedence of all operators. `^cat|dog$` means "cat at the
beginning, or dog at the end". `^(cat|dog)$` means that the whole text is one of the two words.

### matches and find

`text.matches(regex)` tests whether the *whole* text fits the expression, so `^` and `$` aren't needed.
`Matcher.find()` looks for the next part that fits, anywhere in the text. `Matcher.lookingAt()` requires a match at
the beginning, but not up to the end.

```java
String text = "Room 42";
System.out.println(text.matches("\\d+"));
System.out.println(text.matches(".*\\d+.*"));
Matcher matcher = Pattern.compile("\\d+").matcher(text);
System.out.println(matcher.matches());
System.out.println(matcher.lookingAt());
System.out.println(matcher.find() + " " + matcher.group() + " " + matcher.start());
```
```output
false
true
false
false
true 42 5
```

> Common mistake: using `matches` to check whether a text *contains* a pattern. `"Room 42".matches("\\d+")` is
> `false`. `Pattern.compile("\\d+").matcher(text).find()` is the right test.

### Greedy, reluctant and possessive

The quantifiers `*`, `+`, `?` and `{n,m}` are *greedy*: they take as much text as possible and give some back only
if the rest of the expression doesn't fit otherwise. A `?` after the quantifier makes it *reluctant*: it takes as
little as possible. A `+` after it makes it *possessive*: it takes as much as possible and never gives anything
back.

```java
String html = "<b>one</b> <b>two</b>";
System.out.println(html.replaceFirst("<b>.*</b>", "X"));
System.out.println(html.replaceFirst("<b>.*?</b>", "X"));
System.out.println("aaa".matches("a+a"));
System.out.println("aaa".matches("a++a"));
```
```output
X
X <b>two</b>
true
false
```

The greedy `.*` runs to the last `</b>`, so the whole text is one match. The reluctant `.*?` stops at the first
`</b>`. The possessive `a++` takes all three letters, and nothing is left for the final `a`, so the match fails.

Giving text back and trying again is called *backtracking*. Expressions with repeated groups, such as `(.*a){12}b`,
can need a number of steps that grows extremely fast with the length of a text that doesn't match. An attacker can
use this to block a server. OpenJDK avoids the problem only in simple cases. Clear, non-overlapping expressions,
possessive quantifiers and a limit for the input length help.

## 14. Pattern, Matcher, groups and replacing

### Compiling a Pattern

`Pattern.compile(regex)` turns an expression into a `Pattern` object. An invalid expression such as `[a` throws a
`PatternSyntaxException`, which is unchecked. `String.matches` and `replaceAll` compile the expression on every
call. A pattern that is used often should be compiled once and stored in a `static final` field.

A `Pattern` is immutable and can be shared between threads. A `Matcher` holds the state of one search and must not
be shared. `pattern.matcher(text)` creates a new one, and `matcher.reset()` starts again from the beginning.

Flags change how a pattern works. They are passed as the second argument of `compile` and combined with the
operator `|`, or written into the expression, as in `(?i)java`.

- `CASE_INSENSITIVE` ignores case, by default only for ASCII letters. `UNICODE_CASE` in addition covers letters
  such as é.
- `MULTILINE` lets `^` and `$` match at the beginning and end of each line, not only of the whole input.
- `DOTALL` lets the dot match line ends too.
- `COMMENTS` ignores whitespace in the expression and allows comments that start with `#`.

### Groups

Parentheses form a *capturing group*. The groups are numbered from left to right by their opening parenthesis,
starting at 1. `group(0)`, the same as `group()`, is the whole match. `(?<name>...)` creates a group with a name,
and `(?:...)` groups without capturing and gets no number.

```java
Pattern date = Pattern.compile("(?<year>\\d{4})-(?<month>\\d{2})(-(\\d{2}))?");
Matcher m = date.matcher("from 2024-05 to 2025-01-31");
while (m.find()) {
	String day = m.group(4);
	System.out.println(m.group() + ": " + m.group("year") + " " + m.group(2) + " " + day);
}
System.out.println(m.groupCount());
```
```output
2024-05: 2024 05 null
2025-01-31: 2025 01 31
4
```

A group that took no part in the match returns `null` and not an empty string. That is why `group(4)` is `null` for
`2024-05`. `groupCount()` returns the number of groups in the pattern without group 0. It doesn't count the matches
in the text.

Calling `group()` before a successful `matches`, `find` or `lookingAt` throws an `IllegalStateException`. A group
number that doesn't exist throws an `IndexOutOfBoundsException`, and an unknown group name an
`IllegalArgumentException`. This example throws an `IllegalStateException`, because no search was started:

```java throws
Matcher m = Pattern.compile("(\\d+)").matcher("Room 42");
System.out.println(m.group(1));
```

A *backreference* such as `\1` matches the same text that group 1 has matched. The expression `\b(\w+) \1\b` finds
repeated words, for example `the the`.

### Replacing with groups

In the replacement text of `replaceAll` and `replaceFirst`, `$1` stands for group 1 and `${name}` for a named
group. A real dollar sign needs a backslash. For replacement text from outside, `Matcher.quoteReplacement(text)`
removes the special meaning of `$` and `\`. Since Java 9, `Matcher.replaceAll` also accepts a function that
computes each replacement.

```java
System.out.println("Lovelace Ada".replaceAll("(\\w+) (\\w+)", "$2 $1"));
System.out.println("price: X".replaceAll("X", Matcher.quoteReplacement("$5")));
Matcher m = Pattern.compile("\\d+").matcher("2 apples, 10 pears");
System.out.println(m.replaceAll(r -> "" + Integer.parseInt(r.group()) * 2));
```
```output
Ada Lovelace
price: $5
4 apples, 20 pears
```

`"price: X".replaceAll("X", "$5")` would throw an `IndexOutOfBoundsException`, because `$5` means group 5 and the
expression has no such group. The method `replace` has no special characters, so `"price: X".replace("X", "$5")`
works without any escape.

### Lookahead and all matches

A *lookahead* `(?=...)` checks what follows without making it part of the match, and `(?!...)` checks that
something doesn't follow. `(?<=...)` and `(?<!...)` do the same for the text before the position. The expression
`\d+(?= EUR)` finds the number in `20 EUR` but not in `20 USD`, and the match itself is only `20`.

`matcher.results()`, available since Java 9, returns a `Stream<MatchResult>` with all remaining matches. It
replaces a `while (m.find())` loop when all the matches are collected.

```java
String text = "Pay 20 EUR and 35 USD, then 7 EUR";
List<String> euros = Pattern.compile("\\d+(?= EUR)").matcher(text).results()
		.map(MatchResult::group).toList();
System.out.println(euros);
```
```output
[20, 7]
```

Regular expressions work well for flat text such as dates, codes and log lines. They are the wrong tool for nested
formats such as HTML, XML or JSON, because an ordinary Java expression can't count matching pairs of any depth. A
parser for the format is needed there.
