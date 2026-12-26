---
title: Data Types, Variables and Operators
pdf: Java Guide - 01 Data Types and Operators.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Data Types, Variables and Operators

This chapter is about the smallest building blocks of a Java program: the values, the variables that hold them, the
operators that combine them, arrays, and the statements that decide what runs next.

**In this chapter:**

- The eight primitive types
- Literals
- Variables, scope and `final`
- Integer arithmetic and overflow
- Floating-point numbers and `BigDecimal`
- Conversions and casts
- Numeric promotion, compound assignment and `char` arithmetic
- Evaluation order, precedence and logical operators
- Bit and shift operators
- Wrapper classes and boxing
- Arrays
- The `Arrays` class and copying
- Control flow
- Passing arguments by value

## 1. The eight primitive types

### Sizes and ranges

Java has exactly eight primitive types: `byte`, `short`, `int`, `long`, `float`, `double`, `char` and `boolean`.
Every other type, including `String` and every array, is a reference type. A variable of a primitive type holds the
value itself. A variable of a reference type holds a reference to an object, or `null`.

| Type | Bits | Range or content |
|---|---|---|
| `byte` | 8 | -128 to 127 |
| `short` | 16 | -32,768 to 32,767 |
| `int` | 32 | -2,147,483,648 to 2,147,483,647 |
| `long` | 64 | about -9.2 to 9.2 quintillion (-2^63 to 2^63 - 1) |
| `float` | 32 | IEEE 754 single precision, about 6 to 9 significant decimal digits |
| `double` | 64 | IEEE 754 double precision, about 15 to 17 significant decimal digits |
| `char` | 16 | 0 to 65,535, an unsigned UTF-16 code unit |
| `boolean` | not specified | `true` or `false` |

The sizes of the numeric primitive types are fixed by the Java language. An `int` has 32 bits on every operating
system and every processor, unlike in C, where the size depends on the platform. The size of a `boolean` is the
exception: the specification only says that it has two values. HotSpot uses one byte for each element of a
`boolean[]`.

The four signed integer types `byte`, `short`, `int` and `long` use two's complement. For that reason each of them
has one more negative value than positive values: a `byte` reaches -128, but only 127. `char` is the only unsigned
primitive number type. Java has no `unsigned int` keyword.

The limits of a primitive number type are available as constants of its wrapper class. `Integer.MAX_VALUE` and
`Long.MIN_VALUE` are examples, and `Integer.SIZE` and `Integer.BYTES` give the size in bits and in bytes.

```java
System.out.println(Integer.MAX_VALUE);
System.out.println(Long.MAX_VALUE);
System.out.println((int) Character.MAX_VALUE);
System.out.println(Long.SIZE + " bits, " + Long.BYTES + " bytes");
```
```output
2147483647
9223372036854775807
65535
64 bits, 8 bytes
```

### MIN_VALUE of floating-point types

`Double.MIN_VALUE` is not the most negative `double`. It is the smallest value greater than zero, `4.9E-324`. The
most negative finite `double` is `-Double.MAX_VALUE`. The same trap exists with `Float.MIN_VALUE`. For the integer
types, `MIN_VALUE` really is the most negative value.

> Common mistake: starting a search for the largest number with `double max = Double.MIN_VALUE`. If all numbers are
> negative, the result is wrong. Start with `Double.NEGATIVE_INFINITY` or with the first element.

### Choosing a type

`int` is the normal choice for whole numbers, and `double` for numbers with a fraction. A `long` is needed for
values beyond about 2.1 billion, such as milliseconds since 1970 or file sizes. `byte` and `short` are mainly
useful in large arrays, because a single local `byte` variable normally saves no memory: the JVM gives a local
`byte`, `short`, `int` or `char` a slot of the same size, and it computes with `int` values anyway.

A `boolean` is not a number in Java. It can't be cast to an `int`, and an `int` can't be used as a condition. The
code `if (1)` or `while (count)` with an `int` variable doesn't compile, although it does in C. The condition has
to be written as a comparison, for example `while (count != 0)`.

## 2. Literals

### Integer literals

An integer literal without a suffix has the type `int`. With the suffix `L` or `l` it is a `long`. The capital `L`
is better, because the small `l` looks like the digit 1. An `int` literal that doesn't fit into 32 bits is a
compile error, even if the variable on the left is a `long`. This line doesn't compile:

```java error
long population = 8000000000;
```

The literal `8000000000` is too large for an `int`, and the type of the variable plays no part in reading the
literal. `long population = 8_000_000_000L;` is correct.

Integer literals can be written in four number systems. The prefix `0x` starts a hexadecimal literal, `0b` a binary
one, and a plain leading `0` an octal one. The octal form causes errors: `010` is 8, and `09` doesn't compile,
because 9 is not an octal digit.

```java
System.out.println(0xFF);
System.out.println(0b1111_1111);
System.out.println(0377);
System.out.println(010 + 1);
```
```output
255
255
255
9
```

A hexadecimal, octal or binary `int` literal describes the 32 bits of the value, so it can stand for a negative
number. `0xFFFFFFFF` is a valid `int` literal with the value -1. The decimal literal `4294967295` describes the
same bits, but it doesn't compile as an `int`, because a decimal literal is never negative by itself.

### Underscores in numbers

Underscores may separate the digits of a number literal, as in `1_000_000`. They don't change the value. An
underscore is only allowed between digits: `_100` is an identifier and not a number, and `100_`, `0x_FF`, `3_.14`
and `100_L` don't compile. Several underscores in a row, as in `1__000`, are allowed.

### Floating-point, char and boolean literals

A literal with a decimal point or an exponent is a `double`: `1.5`, `.5`, `2.` and `1e3` are all `double` values.
The suffix `f` or `F` makes a `float`, and the optional suffix `d` or `D` a `double`, so `1d` is a `double` too. A
`double` is never converted to `float` without a cast, not even as a literal. The following line doesn't compile:

```java error
float price = 9.99;
```

The declaration `float price = 9.99f;` works. `float price = 9;` also compiles, because `9` is an `int`, and an
`int` is converted to `float` automatically.

A `char` literal holds one UTF-16 code unit in single quotes: `'A'`, `'7'`, `'\n'` or `'\u0041'`, which is the
letter A. An empty `char` literal `''` doesn't compile, and neither does `'ab'`. The common escapes are `\n` (line
feed), `\r` (carriage return), `\t` (tab), `\'`, `\"` and `\\`.

The only `boolean` literals are `true` and `false`. They are reserved words, like the literal `null`, and can't be
used as names. `True` with a capital letter is an ordinary identifier and not a `boolean` value.

## 3. Variables, scope and final

### Default values and definite assignment

Fields and array elements get a default value when the object, class or array is created. The default is 0 for the
integer types, `0.0` for `float` and `double`, `'\u0000'` for `char`, `false` for `boolean` and `null` for every
reference type.

```java
class Settings {
	int retries;
	double factor;
	boolean active;
	String name;
	char code;
}
Settings s = new Settings();
System.out.println(s.retries + " " + s.factor + " " + s.active + " " + s.name);
System.out.println((int) s.code);
```
```output
0 0.0 false null
0
```

Local variables have no default value. The compiler demands *definite assignment*: on every path to a use of the
variable, a value must have been assigned before. The next example doesn't compile, because `level` has no value
when `points` is 50 or less:

```java error
int points = 70;
String level;
if (points > 50) {
	level = "high";
}
System.out.println(level);
```

The definite assignment check doesn't look at the values of ordinary variables. It doesn't help that `points` is 70
a line earlier. Adding an `else` branch that also assigns `level` fixes the code. A local variable that is never
read may stay without a value; only the use of an unassigned variable is an error.

### Local variables with var

Since Java 10, a local variable can be declared with `var`. The compiler takes the type from the expression on the
right. The variable is still statically typed: after `var count = 10;` the type of `count` is `int` forever, and
`count = "ten";` doesn't compile. `var` doesn't make Java a dynamic language, and it has no cost at run time.

`var` needs an initializer with a clear type. These declarations don't compile:

- `var x;` because there is no initializer
- `var x = null;` because `null` has no useful type
- `var x = {1, 2};` because an array initializer needs a target type
- `var f = () -> 5;` because a lambda expression needs a target type
- `var a = 1, b = 2;` because `var` allows only one variable per declaration

`var` works for local variables, for the variables of `for` and enhanced `for` loops, for resources of a
`try`-with-resources statement, and since Java 11 for the parameters of a lambda. It isn't allowed for fields,
method parameters or return types. This class doesn't compile, because of the field:

```java error
class Counter {
	var count = 0;
}
```

With `var` the inferred type is the exact type of the initializer. `var list = new ArrayList<String>();` gives an
`ArrayList<String>` variable and not a `List<String>`. `var list = new ArrayList<>();` compiles too, but the result
is an `ArrayList<Object>`, which is rarely wanted. `var` is not a reserved word, so old code with a variable called
`var` still compiles, but a class can't be named `var` any more.

### Scope and shadowing

The scope of a local variable goes from its declaration to the end of the block it is declared in. A variable
declared in the header of a `for` loop exists only in that loop. Two blocks next to each other may use the same
variable name, but a block inside another block can't declare a local variable whose name is already used by an
outer local variable or parameter. This doesn't compile:

```java error
int total = 10;
for (int i = 0; i < 3; i++) {
	int total = i;
}
```

A local variable or parameter may have the same name as a field. It then *shadows* the field: the simple name means
the local variable, and the field is reached with `this.name`. Forgetting `this` in a constructor or setter is a
classic error. The compiler accepts it, because assigning a parameter to itself is legal:

```java
class Person {
	String name;
	Person(String name) {
		name = name;
	}
}
System.out.println(new Person("Ada").name);
```
```output
null
```

The constructor assigns the parameter `name` to itself, so the field keeps its default value `null`. The correct
line is `this.name = name;`.

### Final variables

A `final` variable can be assigned only once. The value doesn't have to be given in the declaration: a `final`
local variable without an initializer is a *blank final* and can be assigned later, as long as the compiler can
prove that this happens exactly once. A `final` instance field must have its value at the end of every constructor.

```java
final int limit;
if (System.nanoTime() > 0) {
	limit = 10;
} else {
	limit = 20;
}
final int[] numbers = {1, 2, 3};
numbers[0] = 99;
System.out.println(numbers[0]);
```
```output
99
```

`final` protects the variable and not the object. The `final` array variable `numbers` can never refer to another
array, but the elements of the array can change. The same is true for a `final` list: `add` works, a new assignment
doesn't compile.

A `final` variable of a primitive type or `String` that is initialized with a constant expression is a *constant
variable*. The compiler copies its value into the classes that use it. If a library changes
`public static final int MAX = 10` to 20, classes that were compiled against the old version still use 10 until
they are compiled again.

### Names

A Java identifier may contain letters, digits, `_` and `$`, but it can't start with a digit. Java is
case-sensitive, so `count` and `Count` are different names. By convention variables and methods use `camelCase`,
classes `PascalCase`, and constants `UPPER_CASE`. A single underscore `_` is a keyword since Java 9 and can't be
used as a normal variable name.

## 4. Integer arithmetic and overflow

### Division and remainder

A division of two integers gives an integer. The fraction is cut off towards zero, not rounded: `7 / 2` is 3, and
`-7 / 2` is -3. The type of the variable that gets the result doesn't matter. With `double half = 1 / 2;` the
division is done with `int` values first, and the variable gets `0.0`. One operand has to be a `double`, as in
`1 / 2.0`.

The remainder operator `%` follows the rule `(a / b) * b + a % b == a`. Because the division cuts towards zero, the
result of `%` is 0 or has the sign of the left operand, the dividend. The sign of the right operand has no effect.

```java
System.out.println(7 / 2 + " " + 7 % 2);
System.out.println(-7 / 2 + " " + -7 % 2);
System.out.println(7 / -2 + " " + 7 % -2);
System.out.println(1 / 2 * 100);
System.out.println(100 * 1 / 2);
```
```output
3 1
-3 -1
-3 1
0
50
```

The last two lines show that the order matters in integer arithmetic: `1 / 2` is already 0 before the
multiplication. When a percentage is computed with integers, multiply first and divide last.

> Common mistake: testing for odd numbers with `n % 2 == 1`. For negative odd numbers `n % 2` is -1, so the test
> fails. `n % 2 != 0` is correct for all numbers.

`Math.floorDiv` and `Math.floorMod` round towards negative infinity instead of towards zero. The result of
`floorMod` is 0 or has the sign of the divisor, which is what an index into a ring of positions needs.
`Math.floorMod(-1, 7)` is 6, while `-1 % 7` is -1. For two operands with the same sign, `floorMod` and `%` give the
same result.

Dividing an integer by zero throws an `ArithmeticException` with the message `/ by zero`. The same happens with
`x % 0`. The value of the left operand plays no part: `0 / 0` with `int` values throws the exception too.

### Overflow

The operators `+`, `-` and `*` never report an integer overflow in Java. The result is cut to the lowest 32 bits
for `int` or 64 bits for `long`, so a value that is too large wraps around to the other end of the range.
`Integer.MAX_VALUE + 1` is `Integer.MIN_VALUE`, without an exception or a warning.

```java
int max = Integer.MAX_VALUE;
System.out.println(max + 1);
long micros = 24 * 60 * 60 * 1000 * 1000;
System.out.println(micros);
long right = 24L * 60 * 60 * 1000 * 1000;
System.out.println(right);
```
```output
-2147483648
500654080
86400000000
```

The number of microseconds in a day is wrong in the second line, because all operands are `int` literals and the
whole product is computed as an `int`. The conversion to `long` happens after the overflow. One `L` at the first
factor makes the whole computation use `long`.

Some results surprise because the negative range has one more value. `Math.abs(Integer.MIN_VALUE)` returns
`Integer.MIN_VALUE`, which is negative, because +2,147,483,648 is not an `int`. For the same reason
`-Integer.MIN_VALUE` and `Integer.MIN_VALUE / -1` are again `Integer.MIN_VALUE`.

### Exact arithmetic

The `Math` class has methods that throw an `ArithmeticException` instead of wrapping around: `addExact`,
`subtractExact`, `multiplyExact`, `incrementExact`, `decrementExact` and `negateExact`, each for `int` and `long`.
`Math.toIntExact(long)` converts a `long` to an `int` and throws if the value doesn't fit. `Math.absExact` exists
since Java 15. The next call throws an `ArithmeticException` with the message `integer overflow`:

```java throws
int stock = Integer.MAX_VALUE;
int newStock = Math.addExact(stock, 1);
System.out.println(newStock);
```

`BigInteger` holds whole numbers of any practical size and doesn't overflow like `int` or `long`. It is a class, so
the operators `+` and `*` don't work with it. The methods `add`, `subtract`, `multiply`, `divide`, `mod` and `pow`
return a new `BigInteger`, because the objects are immutable. `BigInteger.valueOf(2).pow(100)` is an exact number
with 31 digits.

A comparison by subtraction can overflow too. `a - b` is negative for `a = Integer.MAX_VALUE` and `b = -1`,
although `a` is larger. `Integer.compare(a, b)` gives the right answer for all values.

## 5. Floating-point numbers and BigDecimal

### Why 0.1 + 0.2 is not 0.3

`float` and `double` store numbers in binary, as a sum of powers of two. A decimal fraction such as 0.1 has no
exact binary form, so the nearest possible value is stored. The small errors become visible in calculations.
Fractions such as 0.5, 0.25 and 0.75 are exact, because they are sums of powers of two.

```java
System.out.println(0.1 + 0.2);
System.out.println(0.1 + 0.2 == 0.3);
System.out.println(0.5 + 0.25 == 0.75);
System.out.println(0.1f == 0.1);
```
```output
0.30000000000000004
false
true
false
```

The comparison `0.1f == 0.1` is `false`, because the `float` is converted to `double` before the comparison, and
the two nearest values of 0.1 in 24 bits and in 53 bits of precision are different numbers. `0.5f == 0.5` is
`true`.

Computed `double` values should be compared with a tolerance: `Math.abs(a - b) < 1e-9`. The right tolerance depends
on the size of the numbers. Every `int` value fits exactly into a `double`, but not every `long`: above 2^53
(9,007,199,254,740,992) a `double` can't represent all whole numbers, so `(double) 9007199254740993L` becomes
`9.007199254740992E15`.

### Infinity, NaN and negative zero

Floating-point division by zero throws no exception. `1.0 / 0` is `Infinity`, `-1.0 / 0` is `-Infinity`, and
`0.0 / 0` is `NaN`, "not a number". `Math.sqrt(-1)` also returns `NaN`. An overflow of `double` gives an infinity:
`Double.MAX_VALUE * 2` is `Infinity`.

`NaN` is not equal to anything, not even to itself. Every comparison with `<`, `>`, `<=`, `>=` or `==` that has a
`NaN` operand is `false`, and only `!=` is `true`. The test `x == Double.NaN` is therefore always `false`. The
method `Double.isNaN(x)` is the right test. Arithmetic with `NaN` gives `NaN` again.

```java
double nan = 0.0 / 0;
System.out.println(nan == nan);
System.out.println(Double.isNaN(nan));
System.out.println(Double.valueOf(nan).equals(Double.NaN));
System.out.println(0.0 == -0.0);
System.out.println(Double.valueOf(0.0).equals(-0.0));
System.out.println(1 / -0.0);
```
```output
false
true
true
true
false
-Infinity
```

`Double.equals` and `Double.compare` treat the special values differently from the operator `==`. For `equals`,
`NaN` is equal to `NaN`, and `0.0` is not equal to `-0.0`. `Double.compare` puts `-0.0` before `0.0` and `NaN`
after every other value, even after `Infinity`. This total order is what makes sorting a `double[]` with
`Arrays.sort` well defined.

### Rounding with Math

`Math.round(double)` returns a `long`, and `Math.round(float)` returns an `int`. Ties are rounded towards positive
infinity, so `Math.round(2.5)` is 3, but `Math.round(-2.5)` is -2. `Math.floor` goes down, `Math.ceil` goes up, and
both return a `double`. `Math.rint` returns the nearest whole number as a `double` and rounds ties to the even
neighbour.

| Value | `(int)` cast | `Math.floor` | `Math.ceil` | `Math.round` | `Math.rint` |
|---|---|---|---|---|---|
| 2.5 | 2 | 2.0 | 3.0 | 3 | 2.0 |
| 2.7 | 2 | 2.0 | 3.0 | 3 | 3.0 |
| -2.5 | -2 | -3.0 | -2.0 | -2 | -2.0 |
| -2.7 | -2 | -3.0 | -2.0 | -3 | -3.0 |

### BigDecimal for exact decimals

`BigDecimal` stores decimal numbers exactly, as a whole number and a scale (normally the number of digits after the
decimal point). It is the usual choice for money. A `BigDecimal` should be created from a `String` or with
`BigDecimal.valueOf`. The constructor with a `double` takes over the inexact binary value of the `double`.

```java
System.out.println(new BigDecimal("0.1").add(new BigDecimal("0.2")));
System.out.println(BigDecimal.valueOf(0.1));
System.out.println(new BigDecimal(0.1));
```
```output
0.3
0.1
0.1000000000000000055511151231257827021181583404541015625
```

`BigDecimal.equals` compares the value and the scale, so `2.0` and `2.00` are not equal. `compareTo` compares only
the numeric value and returns 0 for them. To compare amounts, use `a.compareTo(b) == 0`.

```java
BigDecimal a = new BigDecimal("2.0");
BigDecimal b = new BigDecimal("2.00");
System.out.println(a.equals(b));
System.out.println(a.compareTo(b));
System.out.println(a.multiply(b));
```
```output
false
0
4.000
```

`BigDecimal.divide` with one argument throws an `ArithmeticException` if the exact result has endless digits. For
`BigDecimal ten = new BigDecimal("10")`, the call `ten.divide(new BigDecimal("3"))` throws.

A `BigDecimal` division needs a rounding mode, usually together with a scale, when the result may be endless.
`ten.divide(new BigDecimal("3"), 2, RoundingMode.HALF_UP)` returns `3.33`. `HALF_UP` rounds 2.5 to 3, and
`HALF_EVEN` rounds 2.5 to 2 and 3.5 to 4. `setScale(2, RoundingMode.HALF_UP)` rounds an existing value to two
decimal places.

`BigDecimal` objects are immutable. `price.add(tax);` as a statement of its own has no effect, because the sum is
returned as a new object and thrown away. The result has to be assigned: `price = price.add(tax);`.

## 6. Conversions and casts

### Widening conversions

A widening conversion goes to a type with a larger range and happens automatically, without a cast. The path is
`byte` to `short` to `int` to `long` to `float` to `double`, and `char` to `int` and further. A `long` is converted
to a `float` automatically, although a `float` has only 32 bits, because the range of `float` is larger.

Widening from `int` to `float`, from `long` to `float` and from `long` to `double` can lose precision. The size of
the number stays about right, but the last digits can change. An `int` converted to `double` is always exact.

```java
int exact = 123456789;
float rounded = exact;
double precise = exact;
System.out.println((int) rounded);
System.out.println((int) precise);
```
```output
123456792
123456789
```

There is no automatic conversion between `char` and `short` or between `char` and `byte`, in either direction.
`char` and `short` both have 16 bits, but `char` is unsigned and `short` is signed, so neither range contains the
other. Both directions need a cast. `boolean` can't be converted to or from any other primitive type, not even with
a cast.

### Narrowing conversions

A narrowing conversion needs a cast, because the value may not fit. When an integer type is cast to a smaller
integer type, only the lowest bits are kept. The result can be a completely different number with a different sign.
No exception is thrown.

```java
System.out.println((byte) 130);
System.out.println((byte) 256);
System.out.println((short) 70000);
System.out.println((int) 5_000_000_000L);
System.out.println((int) (char) -1);
```
```output
-126
0
4464
705032704
65535
```

A cast from `double` or `float` to an integer type works differently. The fraction is cut off, and a value that is
too large or too small becomes the largest or smallest value of the target type instead of wrapping around. `NaN`
becomes 0. This holds for the targets `int` and `long`. For `byte`, `short` and `char`, the value is first
converted to `int`, and then the lowest bits are kept.

```java
System.out.println((int) 3.99);
System.out.println((int) -3.99);
System.out.println((int) 1e20);
System.out.println((long) Double.NEGATIVE_INFINITY);
System.out.println((int) Double.NaN);
System.out.println((byte) 300.7);
```
```output
3
-3
2147483647
-9223372036854775808
0
44
```

The result 44 for `(byte) 300.7` comes from two steps: the `double` becomes the `int` 300, and the lowest 8 bits of
300 are 44.

### Constants that fit

The compiler converts a constant expression of type `int` automatically to `byte`, `short` or `char` if the value
fits. `byte b = 100;` compiles, `byte b = 200;` doesn't. The value must be a compile-time constant. A `final`
variable that is initialized with a constant counts, and an ordinary variable doesn't.

After `final int fixed = 100;`, the assignment `byte b = fixed;` compiles, and so does `char letter = 65;`, which
stores the letter A.

An `int` variable without `final` is not a constant expression. The next code doesn't compile, although 100 fits
into a `byte`:

```java error
int changing = 100;
byte b = changing;
```

The automatic narrowing of constants works for assignments but not for method arguments. A method
`static void send(byte value)` can't be called with `send(5)`. The call needs a cast: `send((byte) 5)`. The rule
also never applies to `long` constants: `int x = 5L;` doesn't compile.

### Casts bind tightly

A cast has a higher precedence than the arithmetic operators, so it applies only to the operand right after it.
`(int) 2.7 + 2.7` casts the first number only and gives 4.7. `(int) (2.7 + 2.7)` gives 5. A cast in the wrong place
also hides an overflow: `(long) (a * b)` casts the product after the `int` overflow, and `(long) a * b` multiplies
`long` values.

```java
int a = 100_000;
int b = 100_000;
System.out.println((long) (a * b));
System.out.println((long) a * b);
```
```output
1410065408
10000000000
```

## 7. Numeric promotion, compound assignment and char arithmetic

### Binary numeric promotion

Before an arithmetic operation with two operands, Java brings both to a common type. If one of them is a `double`,
the other becomes a `double`. Otherwise, if one is a `float`, the other becomes a `float`. Otherwise, if one is a
`long`, the other becomes a `long`. In all other cases both become `int`, even two `byte` values.

The result of `byte + byte`, `short * short` or `char + char` is therefore an `int`. The next example doesn't
compile, because the `int` sum can't be stored in a `byte` without a cast:

```java error
byte a = 10;
byte b = 20;
byte sum = a + b;
```

`byte sum = (byte) (a + b);` or `int sum = a + b;` compile. If `a` and `b` are declared `final`, the original line
compiles too, because `a + b` is then a constant expression with the value 30, which fits into a `byte`.

The unary operators `+`, `-` and `~` also promote `byte`, `short` and `char` to `int`. For a `byte` variable `b`,
the declaration `byte c = -b;` doesn't compile. For a `char` variable `c`, the expression `+c` is its number, so
`System.out.println(+c)` prints 97 for `'a'`.

### Compound assignment

A compound assignment such as `x += y` is not only a short form of `x = x + y`. It contains a hidden cast to the
type of the left variable: it means `x = (T) (x + y)`, where `T` is the type of `x`, and `x` is evaluated only
once. For that reason `b += 5` compiles for a `byte`, while `b = b + 5` doesn't.

```java
byte b = 120;
b += 10;
System.out.println(b);
int count = 10;
count *= 1.55;
System.out.println(count);
int n = 5;
n += 3.9;
System.out.println(n);
```
```output
-126
15
8
```

The hidden cast can lose data silently. The `byte` wraps around from 130 to -126, and `10 * 1.55` loses its
fraction, so 15 is stored and not 15.5. The compiler gives no error in these cases.
`javac -Xlint:lossy-conversions` (since Java 20) reports a warning.

The right side of a compound assignment is computed completely before it is combined. `x *= 2 + 3` means
`x = x * (2 + 3)` and not `x * 2 + 3`.

### Arithmetic with char

A `char` is a number in arithmetic expressions. `'a' + 1` is the `int` 98 and not the character `b`. A cast turns
the number back into a character: `(char) ('a' + 1)` is `'b'`. The operators `++` and `+=` work directly on a
`char` variable, because they include the cast.

```java
char c = 'a';
System.out.println(c + 1);
System.out.println((char) (c + 1));
c++;
System.out.println(c);
System.out.println('a' + 'b');
System.out.println('7' - '0');
System.out.println((char) ('A' + 25));
```
```output
98
b
b
195
7
Z
```

The digits `'0'` to `'9'`, the letters `'a'` to `'z'` and `'A'` to `'Z'` have consecutive codes. That is why
`'7' - '0'` is the number 7, and why a loop `for (char c = 'a'; c <= 'z'; c++)` visits the English alphabet. The
code of `'0'` is 48, of `'A'` 65 and of `'a'` 97, so every capital letter comes before every small letter.

### The type of the conditional operator

The conditional operator `condition ? a : b` has one result type for both branches. If both branches are numbers of
different types, numeric promotion usually applies, and the chosen value is converted. `true ? 1 : 2.0` prints
`1.0`, because the common type is `double`.

A constant `int` branch that fits into a `char` is treated as a `char` if the other branch is a `char`. A variable
is not. The following two calls differ only in that point:

```java
char grade = 'X';
int zero = 0;
System.out.println(true ? grade : 0);
System.out.println(true ? grade : zero);
```
```output
X
88
```

## 8. Evaluation order, precedence and logical operators

### Increment and decrement

The prefix form `++i` increases the variable first and has the new value as its result. The postfix form `i++` has
the old value as its result and increases the variable afterwards. As a statement of their own, both do the same.
The operators need a variable: `5++` and `(a + b)++` don't compile.

```java
int i = 5;
System.out.println(i++ + " " + i);
System.out.println(++i + " " + i);
i = i++;
System.out.println(i);
```
```output
5 6
7 7
7
```

The statement `i = i++;` leaves the variable unchanged. The old value 7 is remembered as the result, `i` becomes 8,
and then the assignment writes the remembered 7 back.

### Operands are evaluated from left to right

Java guarantees that the left operand of an operator is evaluated completely before the right one. Method arguments
are also evaluated from left to right. Expressions with several side effects therefore have a defined result in
Java, unlike in C, although they are hard to read.

```java
int i = 1;
int result = i++ + ++i * i;
System.out.println(result + " " + i);
int[] a = {0, 0, 0};
int k = 0;
a[k] = k = 2;
System.out.println(Arrays.toString(a));
```
```output
10 3
[2, 0, 0]
```

The first result is `1 + 3 * 3`: the operands are read from left to right, and the multiplication is still done
before the addition. In `a[k] = k = 2`, the index `k` is evaluated while it is still 0, so the element `a[0]` gets
the value 2.

### Precedence

Precedence decides which operator gets which operands. It doesn't change the left-to-right evaluation of the
operands. The table lists common operators from the strongest to the weakest binding.

| Group | Operators | Example of the effect |
|---|---|---|
| Unary | `++` `--` `!` `~` `-`, casts | `-a * b` is `(-a) * b` |
| Multiplicative | `*` `/` `%` | `a + b * c` is `a + (b * c)` |
| Additive | `+` `-` | `a - b - c` is `(a - b) - c` |
| Shift | `<<` `>>` `>>>` | `1 << 2 + 1` is `1 << 3` |
| Relational | `<` `<=` `>` `>=` `instanceof` | `a + 1 < b` is `(a + 1) < b` |
| Equality | `==` `!=` | `a < b == c < d` compares two results |
| Bitwise and logical | first `&`, then `^`, then bitwise or | `x & 1 == 0` doesn't compile for an `int` |
| Conditional | `&&`, then logical or, then `? :` | `&&` binds stronger than the logical or |
| Assignment | `=` `+=` and others | `a = b = c` is `a = (b = c)` |

For an `int` variable `x`, the expression `x & 1 == 0` doesn't compile, because `==` binds stronger than `&`. Java
reads it as `x & (1 == 0)`, an `int` combined with a `boolean`. The correct form is `(x & 1) == 0`.

Most binary operators group from the left, so `100 / 10 / 5` is `(100 / 10) / 5`, which is 2. The assignment
operators and the conditional operator group from the right. An assignment is an expression with a value, so
`a = b = 5` gives both variables the value 5.

### Short-circuit logic

`&&` and `||` evaluate the right operand only when it is needed. If the left side of `&&` is `false`, the result is
`false`, and the right side isn't evaluated. If the left side of `||` is `true`, the right side isn't evaluated.
This is why `text != null && text.length() > 3` is safe for `null`.

The operators `&`, `|` and `^` also work on `boolean` operands, but they always evaluate both sides. `^` is `true`
if the two operands are different.

```java
int calls = 0;
boolean a = false && ++calls > 0;
boolean b = true || ++calls > 0;
System.out.println(calls);
boolean c = false & ++calls > 0;
boolean d = true | ++calls > 0;
System.out.println(calls);
System.out.println(true ^ true);
```
```output
0
2
false
```

> Common mistake: writing `=` instead of `==`. `if (count = 5)` doesn't compile for an `int`, but
> `if (done = true)` compiles for a `boolean`. It assigns `true`, and the condition is always met. Write
> `if (done)`.

## 9. Bit and shift operators

### Bitwise operators

The operators `&` (and), `|` (or), `^` (exclusive or) and `~` (complement) work on every bit of an integer. They
can't be used with `float` or `double`. For every `int`, `~x` is equal to `-x - 1`, so `~5` is -6.

A group of flags can be stored in one `int`, one bit per flag. `flags | MASK` sets a bit, `flags & ~MASK` clears
it, `flags ^ MASK` flips it, and `(flags & MASK) != 0` tests it.

```java
int read = 1, write = 2, execute = 4;
int flags = read | execute;
System.out.println(flags);
System.out.println((flags & write) != 0);
flags = flags | write;
flags = flags & ~read;
System.out.println(flags + " = " + Integer.toBinaryString(flags));
```
```output
5
false
6 = 110
```

### Shifts

`x << n` moves the bits to the left and fills with zeros. Without overflow this multiplies by 2 to the power of
`n`. `x >> n` is the signed right shift: it fills with copies of the sign bit, so negative numbers stay negative.
`x >>> n` is the unsigned right shift: it fills with zeros. For numbers that aren't negative, `>>` and `>>>` give
the same result. There is no `<<<` operator.

```java
System.out.println(5 << 3);
System.out.println(-16 >> 2);
System.out.println(-16 >>> 28);
System.out.println(-7 >> 1);
System.out.println(-7 / 2);
System.out.println(1 << 32);
System.out.println(1L << 32);
```
```output
40
-4
15
-4
-3
1
4294967296
```

A signed right shift rounds towards negative infinity, and a division cuts towards zero. For odd negative numbers
the results differ: `-7 >> 1` is -4 and `-7 / 2` is -3.

The shift distance is reduced to the size of the left operand. For an `int`, only the lowest 5 bits of the distance
count, so `1 << 32` is the same as `1 << 0`. For a `long`, the lowest 6 bits count. A shift can therefore never
move out all the bits of an `int`.

A `byte` is promoted to `int` before a shift, including its sign. For `byte b = (byte) 0xF0`, the value is -16, and
`b >>> 4` is 268435455 and not 15. The usual fix removes the sign bits first: `(b & 0xFF) >>> 4` is 15.
`Byte.toUnsignedInt(b)` does the same as `b & 0xFF` and returns 240 here.

### Unsigned helpers

Java has no unsigned `int`, but the wrapper classes have methods that read the 32 bits as an unsigned number.
`Integer.toUnsignedString(-1)` returns `4294967295`, `Integer.toUnsignedLong(-1)` returns the same number as a
`long`, and `Integer.compareUnsigned`, `divideUnsigned` and `remainderUnsigned` compute with unsigned values.
Addition and multiplication need no special methods, because the resulting bits are the same for signed and
unsigned numbers.

## 10. Wrapper classes and boxing

### Boxing and unboxing

Every primitive type has a wrapper class: `Byte`, `Short`, `Integer`, `Long`, `Float`, `Double`, `Character` and
`Boolean`. Wrapper objects are needed where only objects are allowed, for example as elements of a `List<Integer>`.
They are immutable, and the classes are `final`.

*Boxing* converts a primitive value to its wrapper automatically, and *unboxing* goes the other way. The compiler
inserts calls such as `Integer.valueOf(5)` and `number.intValue()`. Unboxing `null` throws a
`NullPointerException`, which is easy to miss because no method call is visible. This code compiles and throws one:

```java throws
Integer stored = null;
int count = stored;
System.out.println(count);
```

Boxing goes only to the matching wrapper. `Long id = 5;` doesn't compile, because `5` is an `int` and would be
boxed to an `Integer`. `Long id = 5L;` is correct. In the other direction, unboxing may be followed by a widening
conversion, so `long n = Integer.valueOf(5);` compiles. `Object o = 5;` compiles too and stores an `Integer`.

### The Integer cache

`Integer.valueOf` always returns the same object for the same value between -128 and 127. For other values it may
create a new object on each call, and OpenJDK does so by default. The operator `==` compares two wrapper variables
by reference, so the result depends on the size of the number.

```java
Integer a = 127, b = 127;
Integer c = 1000, d = 1000;
System.out.println(a == b);
System.out.println(c == d);
System.out.println(c.equals(d));
System.out.println(c == 1000);
```
```output
true
false
true
true
```

The comparison `c == 1000` is `true`, because one operand is a primitive value. Then the wrapper is unboxed and
numbers are compared. Two wrapper objects should be compared with `equals`, or with `Objects.equals` if one can be
`null`. The comparisons `<` and `>` always unbox.

> Common mistake: testing code with `==` on `Integer` or `Long` ids only with small numbers. The test passes, and
> the program fails with ids above 127.

`Byte`, `Short`, `Long` and `Character` have similar caches: all `Byte` values, `Short` and `Long` from -128 to
127, and `Character` from 0 to 127. `Boolean.valueOf` returns only the two objects `Boolean.TRUE` and
`Boolean.FALSE`. `Float` and `Double` have no such guarantee.

### Equality across wrapper types

The `equals` method of a wrapper returns `false` if the other object has a different class, even for the same
number. With primitive values, `10 == 10L` is `true`, because the `int` is widened. The comparison of an `Integer`
variable and a `Long` variable with `==` doesn't compile.

```java
Long id = 10L;
System.out.println(id.equals(10));
System.out.println(id.equals(10L));
System.out.println(id == 10);
```
```output
false
true
true
```

In `id.equals(10)`, the argument is boxed to an `Integer`, and an `Integer` is never equal to a `Long`.

### Boxing in expressions

Arithmetic on a wrapper variable unboxes, computes and boxes again. `count++` on an `Integer` variable doesn't
change the object. It makes the variable refer to another `Integer`. In a long loop, a sum declared as `Long`
instead of `long` can create an object in every step, which costs time and memory.

The conditional operator can unbox unexpectedly. If one branch is an `int` and the other an `Integer`, the result
type is `int`. The following code throws a `NullPointerException`, because the chosen branch `null` is unboxed,
although the result is assigned to an `Integer` variable:

```java throws
Integer missing = null;
boolean found = false;
Integer result = found ? 0 : missing;
```

## 11. Arrays

### Creating arrays

An array is an object with a fixed number of elements of one type. The length is set when the array is created and
can never change. `new int[5]` creates five elements with the default value 0, and `new String[5]` creates five
`null` references and no strings. A length of 0 is allowed. A negative length compiles and throws a
`NegativeArraySizeException`.

The short form `int[] a = {1, 2, 3};` works only in a declaration. An assignment or a method argument needs the
long form `new int[] {1, 2, 3}`. An array can't be given a length and values together, so `new int[3] {1, 2, 3}`
doesn't compile.

The brackets may stand after the type or after the name. In `int[] a, b[];` the variable `a` is an `int[]`, but `b`
is an `int[][]`, because the brackets after a name apply only to that variable. Brackets after the type are the
usual style.

### Index and length

Array indexes go from 0 to `length - 1`. Every access is checked at run time, and a wrong index throws an
`ArrayIndexOutOfBoundsException`. Java has no negative indexes that count from the end. `length` of an array is a
field without parentheses, while a `String` has the method `length()`. The index has to be an `int` after
promotion, so a `long` index doesn't compile. This example ends with the message
`Index 3 out of bounds for length 3`:

```java throws
int[] days = {31, 28, 31};
System.out.println(days[3]);
```

### Arrays of arrays

A two-dimensional array in Java is an array whose elements are arrays. The rows are separate objects and can have
different lengths. `new int[3][4]` creates three rows with four elements each. `new int[3][]` creates only the
outer array, and its three rows are `null` until they are assigned. `new int[][4]` doesn't compile, because the
first dimension is required.

```java
int[][] triangle = new int[3][];
System.out.println(triangle[0]);
for (int row = 0; row < triangle.length; row++) {
	triangle[row] = new int[row + 1];
}
System.out.println(triangle.length + " " + triangle[2].length);
System.out.println(Arrays.deepToString(triangle));
```
```output
null
3 3
[[0], [0, 0], [0, 0, 0]]
```

### Arrays and subtypes

Arrays of references are *covariant*: a `String[]` can be assigned to an `Object[]` variable. The array still
remembers its element type. Storing an object of a wrong type compiles, but it throws an `ArrayStoreException` at
run time, as in this example:

```java throws
Object[] objects = new String[2];
objects[0] = "text";
objects[1] = 42;
```

Arrays of primitive types aren't covariant. An `int[]` can't be assigned to a `long[]` or to an `Object[]`,
although a single `int` can be assigned to a `long`. An `int[]` is itself an object, so `Object o = new int[3];`
compiles.

## 12. The Arrays class and copying

### Printing and comparing

Arrays don't override `toString`, `equals` or `hashCode`. `System.out.println` with an `int[]` prints something
like `[I@1b6d3586`, and `a.equals(b)` is the same as `a == b`. The class `java.util.Arrays` has static methods that
look at the contents. For nested arrays, the variants `deepToString` and `deepEquals` are needed.

```java
int[] a = {1, 2, 3};
int[] b = {1, 2, 3};
System.out.println(a.equals(b) + " " + Arrays.equals(a, b));
int[][] m = {{1, 2}, {3}};
int[][] n = {{1, 2}, {3}};
System.out.println(Arrays.equals(m, n) + " " + Arrays.deepEquals(m, n));
System.out.println(Arrays.mismatch(a, new int[] {1, 5, 3}));
```
```output
false true
false true
1
```

`Arrays.equals(m, n)` is `false` for the nested arrays, because it compares the rows with `equals`, and each row is
a different object. `Arrays.mismatch` returns the first index with a difference, or -1 if the arrays are equal.

### Sorting, searching and filling

`Arrays.sort` changes the array itself and returns nothing. `Arrays.sort(a, 1, 4)` sorts only the indexes 1 to 3,
because the end index is exclusive. A `Comparator` can be passed only for arrays of objects, so an `int[]` can't be
sorted in descending order that way. An `Integer[]` can.

`Arrays.binarySearch` needs a sorted array, otherwise the result is undefined. If the value is missing, the result
is `-(insertion point) - 1`, which is always negative. If the value occurs several times, any of its positions may
be returned.

```java
int[] a = {40, 10, 30, 20};
Arrays.sort(a);
System.out.println(Arrays.toString(a));
System.out.println(Arrays.binarySearch(a, 30));
System.out.println(Arrays.binarySearch(a, 25));
Arrays.fill(a, 7);
Arrays.setAll(a, i -> a[i] + i);
System.out.println(Arrays.toString(a));
```
```output
[10, 20, 30, 40]
2
-3
[7, 8, 9, 10]
```

The value 25 would be inserted at index 2, so the search returns `-2 - 1`, which is -3.

### Copying

The assignment `int[] copy = original;` copies only the reference. Both variables refer to the same array. Real
copies are made with `clone()`, `Arrays.copyOf`, `Arrays.copyOfRange` or `System.arraycopy`.

| Call | What it does |
|---|---|
| `a.clone()` | new array with the same length and elements |
| `Arrays.copyOf(a, n)` | new array with length `n`, cut off or filled with default values |
| `Arrays.copyOfRange(a, from, to)` | new array with the indexes `from` to `to - 1`; `to` may be larger than the length |
| `System.arraycopy(a, i, b, j, n)` | copies `n` elements into the existing array `b`, also if `a` and `b` are the same |

`Arrays.copyOf` is the usual way to "grow" an array: `Arrays.copyOf(a, a.length * 2)` returns a larger array, and
the old one stays as it is. `System.arraycopy` creates nothing and throws an `ArrayIndexOutOfBoundsException` if
the target array is too short.

All these copies are *shallow*. For an array of references, the new array contains the same objects. In a copied
`int[][]`, the rows are shared by both arrays:

```java
int[][] grid = {{1, 2}, {3, 4}};
int[][] copy = grid.clone();
copy[0][0] = 99;
copy[1] = new int[] {7, 7};
System.out.println(Arrays.deepToString(grid));
System.out.println(Arrays.deepToString(copy));
```
```output
[[99, 2], [3, 4]]
[[99, 2], [7, 7]]
```

The change of `copy[0][0]` is visible in `grid`, because the row is shared. The replaced row `copy[1]` is visible
only in the copy, because the outer arrays are separate.

## 13. Control flow

### if and else

The condition of an `if` must be a `boolean` or a `Boolean`. A `Boolean` is unboxed, so `null` throws a
`NullPointerException`. Without braces, an `if` controls only the next statement, whatever the indentation looks
like. An `else` belongs to the nearest `if` before it that has no `else` yet.

In `if (a) if (b) x(); else y();` the `else` belongs to `if (b)`. If `a` is `false`, neither `x` nor `y` is called,
even if the `else` is indented to line up with the first `if`. Braces around the inner `if` make the `else` belong
to the outer one.

### The classic switch statement

A classic `switch` statement jumps to the matching `case` label and continues from there. Without a `break`, it
runs into the statements of the next label. This is called *fall-through*. The `default` label is used when no
`case` matches. It may stand anywhere in the block, not only at the end.

```java
int day = 2;
switch (day) {
	case 1:
		System.out.println("Monday");
	case 2:
		System.out.println("Tuesday");
	case 3:
		System.out.println("Wednesday");
		break;
	default:
		System.out.println("another day");
}
```
```output
Tuesday
Wednesday
```

A classic `switch` works with `byte`, `short`, `char`, `int`, their wrapper classes, `String` and enums. It doesn't
work with `long`, `float`, `double` or `boolean` in Java 21. The `case` labels must be constants, and the same
constant twice is a compile error. Strings are compared with the logic of `equals`, so upper and lower case matter.
A `switch` over a `null` value throws a `NullPointerException` if it has no `case null`.

### Loops

A `while` loop checks its condition before each pass, so the body may never run. A `do`-`while` loop checks after
the body, so the body runs at least once, and it needs a semicolon after the condition. All three parts of a `for`
header are optional: `for (;;)` is an endless loop.

A `for` header can also declare several variables of one type and update them together:
`for (int i = 0, j = 5; i < j; i++, j--)` runs three times, with the pairs 0-5, 1-4 and 2-3.

The enhanced `for` loop `for (int x : values)` works with arrays and with every `Iterable`. The loop variable is a
copy of the element (for objects, a copy of the reference). Assigning a new value to it doesn't change the array.
If the array variable is `null`, the loop throws a `NullPointerException`. If the array is empty, the body never
runs.

> Common mistake: a loop variable that is too small for its limit. `for (byte b = 0; b < 128; b++)` never ends,
> because `b` goes from 127 to -128. A loop with `double` steps, such as `for (double d = 0; d != 1.0; d += 0.1)`,
> never ends either, because the sum is never exactly 1.0.

### break, continue and labels

`break` leaves the innermost loop or `switch`, and `continue` starts the next pass of the innermost loop. In a
`for` loop, the update part still runs after `continue`. A *label* in front of an outer loop lets `break` or
`continue` act on that loop instead.

```java
search:
for (int row = 0; row < 3; row++) {
	for (int col = 0; col < 3; col++) {
		if (col == 1 && row == 0) continue search;
		if (row == 2) break search;
		System.out.print(row + "" + col + " ");
	}
}
```
```output
00 10 11 12
```

A `break` inside a `switch` leaves only the `switch`, even if the `switch` is inside a loop. To end the loop from
there, a labeled `break` or a `return` is needed.

### Unreachable statements

A statement that can never run is a compile error in many cases: a statement right after `return`, `break`,
`continue` or `throw`, or after an endless `while (true)` loop without a `break`. The body of `while (false)` is
also an error. `if (false) { ... }` is allowed on purpose, so that debug code can be switched off with a constant.

## 14. Passing arguments by value

### Java always copies the argument

Java passes every argument by value. The parameter is a new variable that gets a copy of the argument. For a
primitive type, the number is copied. For a reference type, the reference is copied, and not the object. Java has
no pass-by-reference: a method can never make a variable of its caller refer to another object.

```java
static void change(int number, int[] values) {
	number = 100;
	values[0] = 100;
	values = new int[] {-1};
}
int number = 1;
int[] values = {1, 2};
change(number, values);
System.out.println(number + " " + Arrays.toString(values));
```
```output
1 [100, 2]
```

The method `change` can modify the array, because its parameter refers to the same array object. The assignment
`values = new int[] {-1}` changes only the parameter, so the caller still has the old array.

### Consequences

A `swap(int a, int b)` method can't exchange two variables of its caller, because it only exchanges its own copies.
A swap works on the elements of an array, for example `swap(int[] a, int i, int j)`. A method that computes a new
value should return it, and the caller has to assign the result.

Immutable objects such as `String` and `Integer` seem to behave like primitive values when they are passed. The
reason is not a different way of passing: these classes have no methods that change the object, so a method can
only assign another object to its parameter, and the caller doesn't see that.

A parameter declared `final` can't be assigned inside the method. It has no effect for the caller, and it doesn't
stop the method from changing the object the parameter refers to. To protect an array from changes, the caller
passes a copy such as `values.clone()`.
