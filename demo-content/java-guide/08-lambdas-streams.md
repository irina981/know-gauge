---
title: Lambdas, Streams and Optional
pdf: Java Guide - 08 Lambdas and Streams.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Lambdas, Streams and Optional

Lambda expressions treat a piece of behaviour as a value, streams process sequences of elements with such pieces,
and `Optional` describes a result that may be missing. This chapter covers the functional interfaces of the JDK,
the stream operations and collectors, and the rules that decide what a stream pipeline really does.

**In this chapter:**

- Functional interfaces
- Lambda syntax and target types
- Captured variables and scope
- Method references
- Composing functions
- How a stream pipeline works
- Transforming and filtering elements
- Limiting, skipping and generating
- Terminal operations and reduction
- Collectors
- Grouping and partitioning
- Primitive streams
- Optional
- Side effects, parallel streams and exceptions

## 1. Functional interfaces

### One abstract method

A functional interface is an interface with exactly one abstract method. A lambda expression can be used wherever a
functional interface is expected, and the lambda becomes the implementation of that one method. The interface may
have any number of `default` and `static` methods, because they are not abstract.

Abstract methods that repeat a public method of `Object` do not count. `Comparator` declares both `compare` and
`equals`, but it is still a functional interface, because every object already has an `equals` method.

The annotation `@FunctionalInterface` is optional. An interface without the annotation works with lambdas too. With
the annotation the compiler reports an error if the interface does not have exactly one abstract method. The
following interface has two, so it does not compile.

```java error
@FunctionalInterface
interface Converter {
    String convert(int value);
    int convertBack(String text);
}
```

### The main interfaces of java.util.function

The package `java.util.function` contains 43 ready-made functional interfaces. Most of them are variations of a few
basic shapes, which differ in the number of parameters and in the result.

| Interface | Method | Takes | Returns |
|---|---|---|---|
| `Supplier<T>` | `get()` | nothing | `T` |
| `Consumer<T>` | `accept(t)` | `T` | nothing |
| `Predicate<T>` | `test(t)` | `T` | `boolean` |
| `Function<T, R>` | `apply(t)` | `T` | `R` |
| `UnaryOperator<T>` | `apply(t)` | `T` | `T` |
| `BiFunction<T, U, R>` | `apply(t, u)` | `T` and `U` | `R` |
| `BinaryOperator<T>` | `apply(a, b)` | two `T` | `T` |

`UnaryOperator<T>` extends `Function<T, T>`, and `BinaryOperator<T>` extends `BiFunction<T, T, T>`. They are used
when the operands and the result have the same type. `BiConsumer` and `BiPredicate` take two arguments. The package
has no interface for three parameters; a program declares its own interface for such cases.

```java
Supplier<String> greeting = () -> "hello";
Predicate<String> isShort = s -> s.length() < 4;
Function<String, Integer> length = s -> s.length();
BinaryOperator<Integer> add = (a, b) -> a + b;
System.out.println(greeting.get() + " " + isShort.test("tea") + " "
        + length.apply("water") + " " + add.apply(2, 3));
```

```output
hello true 5 5
```

### Interfaces for primitive types

Generic interfaces work only with objects, so `Function<Integer, Integer>` boxes its argument and its result. The
package has special versions for `int`, `long` and `double` that avoid boxing. The name tells what is primitive:
`IntPredicate` takes an `int`, `ToIntFunction<T>` returns an `int`, `IntFunction<R>` takes an `int` and returns an
object, and `IntUnaryOperator` maps `int` to `int`. The methods have their own names too, such as `applyAsInt`.

```java
IntUnaryOperator square = n -> n * n;
ToIntFunction<String> size = String::length;
IntFunction<String> stars = n -> "*".repeat(n);
System.out.println(square.applyAsInt(5) + " " + size.applyAsInt("abc"));
System.out.println(stars.apply(4));
```

```output
25 3
****
```

Functional interfaces also exist outside of `java.util.function`. `Runnable` has the method `run()` without a
result, `Callable<V>` has `call()`, which returns a value and may throw a checked exception, and `Comparator<T>`
has `compare`.

## 2. Lambda syntax and target types

### Parameters and body

A lambda expression consists of parameters, an arrow and a body. Parentheses around the parameters may be left out
only if there is exactly one parameter and its type is not written. A lambda without parameters needs `()`. The
types must be written for all parameters or for none of them; since Java 11 `var` is allowed as well, for all or
for none.

```java
Function<String, String> a = s -> s + "!";
Function<String, String> b = (s) -> s + "!";
Function<String, String> c = (String s) -> { return s + "!"; };
BiFunction<Integer, Integer, Integer> d = (var x, var y) -> x * y;
System.out.println(a.apply("a") + b.apply("b") + c.apply("c") + d.apply(3, 4));
```

```output
a!b!c!12
```

The body of a lambda is either an expression or a block in braces. An expression body has no `return` and no
semicolon of its own, and its value is the result. A block body that produces a value needs a `return` statement.
The next lambda does not compile, because its block calculates `n * 2` but returns nothing.

```java error
Function<Integer, Integer> twice = n -> { n * 2; };
```

A lambda with an expression body can also be used for an interface whose method returns `void`, if the expression
is allowed as a statement, such as a method call or an assignment. `Consumer<String> c = s -> list.add(s)`
compiles, and the `boolean` result of `add` is ignored. `Consumer<Integer> c = n -> n * 2` does not compile,
because `n * 2` is not a statement.

### The target type

A lambda has no type of its own. The compiler derives the type from the context, called the target type: the type
of the variable, of the parameter or of the return value. The same text `x -> x.length() > 3` can be a
`Predicate<String>` in one place and a `Function<String, Boolean>` in another. The two are different types, and one
cannot be assigned to the other.

A lambda does not compile where no functional interface is given as the target type. `var` gives the compiler no
information, and `Object` is not a functional interface, so a lambda can be assigned to neither of them without a
cast. The next statement does not compile.

```java error
var printer = () -> System.out.println("hi");
```

A cast supplies the target type explicitly. `Object task = (Runnable) () -> System.out.println("hi")` compiles,
because the cast says that the lambda is a `Runnable`.

### Creating a lambda does not run it

Evaluating a lambda expression only produces an object that implements the functional interface. The body runs when
the method of the functional interface is called, once for each call. An exception in the body is therefore thrown
at the call and not where the lambda is written.

```java
Supplier<Integer> risky = () -> {
    System.out.println("computing");
    return 42;
};
System.out.println("created");
System.out.println(risky.get() + risky.get());
```

```output
created
computing
computing
84
```

## 3. Captured variables and scope

### Effectively final

A lambda can use local variables of the surrounding method only if they are `final` or effectively final. A
variable is effectively final if its value is never changed after it was initialized, so the word `final` could be
added without an error. The next code does not compile, because `count` is changed inside the lambda.

```java error
int count = 0;
List<String> names = List.of("Ana", "Ben");
names.forEach(name -> count++);
System.out.println(count);
```

A change after the lambda is just as wrong as a change inside it. If a local variable gets a new value anywhere in
the method, the variable is not effectively final, and no lambda may use it. The usual fix is a second variable,
such as `int limit = value;`, that is assigned once.

The reason for the rule is that a lambda copies the value of a local variable when the lambda is created. The
lambda may run after the method has ended, when the local variable no longer exists. The rule guarantees that the
copy and the original never differ.

### Fields and objects may change

The effectively final rule covers only local variables and parameters. A lambda may read and change instance fields
and static fields. It may also change an object that an effectively final variable refers to, because the variable
itself stays the same. The one-element array in the next example is such a workaround. It compiles, but it is not
safe if several threads run the lambda.

```java
int[] counter = {0};
Runnable increment = () -> counter[0]++;
increment.run();
increment.run();
System.out.println(counter[0]);
```

```output
2
```

The variable of an enhanced `for` loop is a new variable in every round, so a lambda may capture it. The index `i`
of a classic `for (int i = 0; ...; i++)` loop is one variable that changes, so a lambda may not capture it.

```java
List<Supplier<String>> suppliers = new ArrayList<>();
for (String s : List.of("a", "b", "c")) {
    suppliers.add(() -> s + s);
}
for (Supplier<String> supplier : suppliers) System.out.print(supplier.get() + " ");
```

```output
aa bb cc 
```

### this and names inside a lambda

A lambda does not open a new scope for names. A parameter of a lambda must not have the same name as a local
variable of the surrounding method. The next code does not compile, because `s` is declared twice.

```java error
String s = "outer";
Function<String, Integer> length = s -> s.length();
```

Inside a lambda, `this` means the object of the surrounding class. Inside an anonymous class, `this` means the
anonymous object itself. An anonymous class can also implement an interface with several abstract methods and can
have fields; a lambda can do neither.

```java
class Button {
    Supplier<String> lambda() { return () -> this.toString(); }
    Supplier<String> anonymous() {
        return new Supplier<>() {
            public String get() { return this.toString(); }
            public String toString() { return "anonymous object"; }
        };
    }
    public String toString() { return "button"; }
}
System.out.println(new Button().lambda().get() + ", " + new Button().anonymous().get());
```

```output
button, anonymous object
```

## 4. Method references

### The four kinds

A method reference is a short form for a lambda that only calls one existing method. It is written with two colons
and without parentheses after the method name. There are four kinds:

| Kind | Example | Same as the lambda |
|---|---|---|
| Static method | `Integer::parseInt` | `s -> Integer.parseInt(s)` |
| Method of a given object | `System.out::println` | `x -> System.out.println(x)` |
| Method of the first argument | `String::length` | `s -> s.length()` |
| Constructor | `ArrayList::new` | `() -> new ArrayList<>()` |

In the third kind the class name stands before the colons, although the method is not static. The first argument of
the functional interface becomes the object on which the method is called, and the other arguments are passed to
the method. `String::compareTo` therefore fits a `Comparator<String>`: it means `(a, b) -> a.compareTo(b)`.

```java
Function<String, Integer> parse = Integer::parseInt;
String text = "stream";
Function<String, Boolean> startsWith = text::startsWith;
BiFunction<String, String, Boolean> contains = String::contains;
System.out.println(parse.apply("12") + 1);
System.out.println(startsWith.apply("str") + " " + contains.apply("lambda", "mb"));
```

```output
13
true true
```

### Constructor references

A constructor reference such as `StringBuilder::new` chooses the constructor by the target type. As a
`Supplier<StringBuilder>` it calls the constructor without arguments, and as a `Function<String, StringBuilder>` it
calls the one with a `String`. An array constructor reference such as `String[]::new` takes the length and is the
same as `n -> new String[n]`.

```java
record User(String name) { }
Function<String, User> create = User::new;
IntFunction<int[]> newArray = int[]::new;
System.out.println(create.apply("Ana") + " " + newArray.apply(3).length);
```

```output
User[name=Ana] 3
```

### When a method reference differs from the lambda

A method reference to a given object evaluates the part before the colons immediately. If this part is `null`, the
`NullPointerException` is thrown when the method reference is created. The lambda `() -> name.length()` evaluates
`name` only when it is called, so the same mistake appears later. In the next example the second line throws
although nobody calls `size.get()`.

```java throws
String name = null;
Supplier<Integer> size = name::length;     // NullPointerException here
System.out.println("never printed");
```

A method reference does not compile if it is ambiguous. For a `Function<Integer, String>`, the reference
`Integer::toString` fits both the static method `Integer.toString(int)` and the instance method `toString()`. The
lambda `n -> n.toString()` or the reference `String::valueOf` solves the problem.

```java error
Function<Integer, String> f = Integer::toString;
```

## 5. Composing functions

### andThen and compose

`Function` has two default methods that connect two functions. `f.andThen(g)` first applies `f` and then `g`.
`f.compose(g)` works the other way round and applies `g` first. `Function.identity()` returns a function that gives
back its argument.

```java
Function<Integer, Integer> addOne = n -> n + 1;
Function<Integer, Integer> timesTen = n -> n * 10;
System.out.println(addOne.andThen(timesTen).apply(2));
System.out.println(addOne.compose(timesTen).apply(2));
```

```output
30
21
```

With the argument 2, `andThen` calculates (2 + 1) * 10 = 30, and `compose` calculates 2 * 10 + 1 = 21. `BiFunction`
has `andThen` but no `compose`, because a single function cannot deliver its two arguments. `Consumer.andThen` runs
two consumers one after the other with the same argument.

### Combining predicates

`Predicate` has the default methods `and`, `or` and `negate`. `and` and `or` are short-circuiting like `&&` and
`||`: if the first predicate decides the result, the second is not called. The static method `Predicate.not`, added
in Java 11, negates a method reference, as in `Predicate.not(String::isBlank)`.

```java
Predicate<String> notNull = s -> s != null;
Predicate<String> isLong = s -> s.length() > 3;
System.out.println(notNull.and(isLong).test(null));
System.out.println(notNull.and(isLong.negate()).test("abc"));
System.out.println(Stream.of("a", " ", "b")
        .filter(Predicate.not(String::isBlank)).toList());
```

```output
false
true
[a, b]
```

In the call `notNull.and(isLong).test(null)` the predicate `isLong` is never asked, so `null` causes no
`NullPointerException`. With the order `isLong.and(notNull)` the same call would throw. A chain is evaluated from
left to right, so `a.or(b).and(c)` means `(a or b) and c`; the usual precedence of `&&` over `||` does not apply to
method calls.

### Functions that return functions

A method can return a lambda that remembers the arguments of the method. The lambda is then a small configurable
function. In the next example each call of `atLeast` creates a predicate with its own minimum.

```java
static Predicate<Integer> atLeast(int minimum) {
    return n -> n >= minimum;
}
Predicate<Integer> adult = atLeast(18);
Predicate<Integer> senior = atLeast(65);
System.out.println(adult.test(30) + " " + senior.test(30));
```

```output
true false
```

## 6. How a stream pipeline works

### Source, intermediate and terminal operations

A stream pipeline has three parts: a source, any number of intermediate operations and one terminal operation. An
intermediate operation such as `filter` or `map` returns a new stream. A terminal operation such as `toList`,
`count` or `forEach` starts the work and produces a result or a side effect.

A `Stream` is not a collection. It stores no elements, it cannot be indexed, and it does not change its source:
`list.stream().sorted().toList()` creates a new list and leaves `list` as it was.

```java
List<String> names = List.of("Cid", "Ana", "Benjamin", "Eva");
List<String> result = names.stream()
        .filter(n -> n.length() == 3)
        .map(String::toUpperCase)
        .sorted()
        .toList();
System.out.println(result + " " + names);
```

```output
[ANA, CID, EVA] [Cid, Ana, Benjamin, Eva]
```

### Sources

- `collection.stream()` makes a stream of the elements of a list, set or queue. A `Map` has no `stream()` method;
  its views do, for example `map.entrySet().stream()`.
- `Stream.of(a, b, c)` makes a stream of its arguments, `Stream.empty()` one without elements, and
  `Stream.ofNullable(x)` one with a single element, or none if `x` is `null`.
- `Arrays.stream(array)` makes a stream of an array; for an `int[]` it returns an `IntStream`.
- `Stream.concat(s1, s2)` connects two streams, first all elements of `s1`, then those of `s2`.
- `"text".chars()` returns an `IntStream` of character values, and `"a\nb".lines()` a `Stream<String>`.

`Stream.of` with an `int[]` does not give the numbers. The array is taken as a single object, so the result is a
`Stream<int[]>` with one element. `Arrays.stream(numbers)` or `IntStream.of(numbers)` is right.

```java
int[] numbers = {1, 2, 3};
System.out.println(Stream.of(numbers).count() + " " + Arrays.stream(numbers).count());
```

```output
1 3
```

### Streams are lazy

Intermediate operations are lazy. They only describe the work, and nothing is executed until a terminal operation
is called. A pipeline without a terminal operation does nothing at all, and the compiler gives no error for it. The
next code prints only "end".

```java
Stream.of("a", "b").filter(s -> {
    System.out.println("filter " + s);
    return true;
});
System.out.println("end");
```

```output
end
```

When the terminal operation starts, the elements run through the pipeline one after another, and not one operation
after another. An element goes through `filter` and `map` before the next element is taken from the source. A
short-circuiting operation such as `findFirst` stops as soon as the result is known, so the element "ccc" in the
next example is never looked at.

```java
Optional<String> first = Stream.of("a", "bb", "ccc")
        .filter(s -> { System.out.println("filter " + s); return s.length() > 1; })
        .map(s -> { System.out.println("map " + s); return s.toUpperCase(); })
        .findFirst();
System.out.println(first.get());
```

```output
filter a
filter bb
map bb
BB
```

### Stateless and stateful operations

`filter`, `map` and `flatMap` are stateless, because they handle each element without knowing the others.
`distinct`, `sorted`, `limit` and `skip` are stateful. `sorted` is the extreme case: it has to receive all elements
before it can pass on the first one. A `sorted()` on an infinite stream therefore never ends and normally leads to
an `OutOfMemoryError`.

### A stream can be used only once

Every stream object can be used for one operation only. A second operation on the same stream object throws an
`IllegalStateException` with the message "stream has already been operated upon or closed". The mistake compiles
and shows up at run time. A program that needs two results creates a new stream from the source for each of them.

```java throws
Stream<String> stream = Stream.of("a", "b");
System.out.println(stream.count());
System.out.println(stream.count());     // IllegalStateException
```

The source of a stream must not be changed while a terminal operation runs. A lambda that adds elements to the
`ArrayList` it is streaming over typically causes a `ConcurrentModificationException`. Changes made before the
terminal operation starts are still seen, because a stream from a collection such as `ArrayList` reads its source
only then.

```java
List<String> list = new ArrayList<>(List.of("a", "b"));
Stream<String> stream = list.stream();
list.add("c");
System.out.println(stream.count());
```

```output
3
```

## 7. Transforming and filtering elements

### filter and map

`filter(predicate)` keeps the elements for which the predicate returns `true`. `map(function)` replaces every
element by the result of the function, so the number of elements stays the same and the type may change. A
`Stream<String>` becomes a `Stream<Integer>` with `map(String::length)`.

The order of the operations matters for the result and for the cost. `filter` after `map` tests the new values, and
`filter` before `map` tests the old ones. If both orders give the same result, filtering first is cheaper, because
fewer elements are converted.

### flatMap

`flatMap(function)` is used when the function returns a stream for each element. The elements of all these streams
are put into one flat stream. With `map` the result would be a stream of streams. If the function returns `null`
for an element, `flatMap` treats it like an empty stream.

```java
record Order(String customer, List<String> items) { }
List<Order> orders = List.of(new Order("Ana", List.of("pen", "ink")),
        new Order("Ben", List.of()), new Order("Cid", List.of("cup")));
System.out.println(orders.stream().map(Order::items).toList());
System.out.println(orders.stream().flatMap(o -> o.items().stream()).toList());
```

```output
[[pen, ink], [], [cup]]
[pen, ink, cup]
```

### mapMulti

`mapMulti`, added in Java 16, also replaces one element by any number of elements. Its lambda gets the element and
a `Consumer`, and it calls the consumer once for every element that should go on. `mapMulti` creates no stream per
element, which can be faster than `flatMap` if there are only a few results for each element. The compiler often
cannot infer the result type, so the type is written before the method name.

```java
List<Integer> result = Stream.of(1, "two", 3.0, 4)
        .<Integer>mapMulti((element, out) -> {
            if (element instanceof Integer n) {
                out.accept(n);
                out.accept(n * 100);
            }
        }).toList();
System.out.println(result);
```

```output
[1, 100, 4, 400]
```

### distinct and sorted

`distinct()` removes duplicates according to `equals`. In an ordered stream it keeps the first of several equal
elements. If a class does not override `equals`, two separate objects are never duplicates for `distinct()`, even
with the same content.

`sorted()` uses the natural order, and `sorted(comparator)` uses the given one. If the elements are not
`Comparable`, `sorted()` compiles, but the terminal operation throws a `ClassCastException`. For ordered streams
the sorting is stable, so elements that compare as equal keep their order.

```java
List<String> words = List.of("pear", "fig", "plum", "fig", "apple");
System.out.println(words.stream().distinct().toList());
System.out.println(words.stream().distinct()
        .sorted(Comparator.comparing(String::length)).toList());
System.out.println(words.stream().sorted(Comparator.reverseOrder()).toList());
```

```output
[pear, fig, plum, apple]
[fig, pear, plum, apple]
[plum, pear, fig, fig, apple]
```

### peek

`peek(consumer)` calls the consumer for each element that passes by and hands the element on unchanged. It is meant
for debugging. `peek` is an intermediate operation, so it does nothing without a terminal operation, in contrast to
`forEach`, which is terminal.

An action in `peek` is not guaranteed to run for every element. Since Java 9 `count()` may skip the pipeline if the
number of elements can be computed from the source. In the next example OpenJDK knows the size of the list, `map`
cannot change it, and so nothing is printed by `peek`.

```java
long count = List.of(1, 2, 3).stream()
        .peek(n -> System.out.println("peek " + n))
        .map(n -> n * 2)
        .count();
System.out.println(count);
```

```output
3
```

## 8. Limiting, skipping and generating

### limit and skip

`limit(n)` passes on at most `n` elements, and `skip(n)` throws away the first `n`. If the stream has fewer
elements, neither of them fails: `skip(10)` on a stream of three elements gives an empty stream. A negative
argument throws an `IllegalArgumentException`. The order of both operations matters: `skip(2).limit(3)` gives the
elements 3 to 5, but `limit(3).skip(2)` gives only the third element.

```java
List<Integer> numbers = List.of(1, 2, 3, 4, 5, 6, 7);
System.out.println(numbers.stream().skip(2).limit(3).toList());
System.out.println(numbers.stream().limit(3).skip(2).toList());
```

```output
[3, 4, 5]
[3]
```

Position also matters for `limit` and `sorted`. `sorted().limit(3)` gives the three smallest elements of the
stream. `limit(3).sorted()` takes the first three elements and sorts only them.

### takeWhile and dropWhile

`takeWhile(predicate)`, added in Java 9, passes elements on until the predicate returns `false` for the first time,
and then it ends the stream. `dropWhile(predicate)` throws elements away until the predicate returns `false` for
the first time, and passes on all the rest without testing it. `filter`, in contrast, tests every element.

```java
List<Integer> numbers = List.of(1, 3, 8, 2, 9);
System.out.println(numbers.stream().takeWhile(n -> n < 5).toList());
System.out.println(numbers.stream().dropWhile(n -> n < 5).toList());
System.out.println(numbers.stream().filter(n -> n < 5).toList());
```

```output
[1, 3]
[8, 2, 9]
[1, 3, 2]
```

In the list 1, 3, 8, 2, 9 the number 2 shows the difference between `filter` and `takeWhile`. The number is smaller
than 5, so `filter` keeps it, but `takeWhile` has already stopped at 8. `takeWhile` is useful for sorted data and
for infinite streams, where `filter` would never end.

### iterate and generate

`Stream.iterate(seed, function)` creates an infinite ordered stream: the seed, then the function applied to it,
then the function applied to that result, and so on. The version with three arguments, added in Java 9, has a
condition in the middle and ends when the condition is `false`, like a `for` loop. `Stream.generate(supplier)`
calls the supplier for each element and creates an infinite unordered stream.

```java
System.out.println(Stream.iterate(1, n -> n * 2).limit(6).toList());
System.out.println(Stream.iterate(1, n -> n < 50, n -> n * 3).toList());
System.out.println(Stream.generate(() -> "x").limit(3).toList());
```

```output
[1, 2, 4, 8, 16, 32]
[1, 3, 9, 27]
[x, x, x]
```

> Common mistake: replacing the condition of `iterate` by a `filter`. `Stream.iterate(1, n -> n + 1).filter(n -> n
> < 10)` never ends on its own, because `filter` keeps asking for the next number. Use the version with three
> arguments or `takeWhile`.

An infinite stream needs a short-circuiting operation such as `limit`, `takeWhile`, `findFirst` or `anyMatch`. Even
a pipeline with a short-circuiting operation may never end, if the element it waits for does not come. Calling
`toList()` on `Stream.generate(() -> 1).distinct().limit(2)` runs forever, because `distinct` never delivers a
second element.

## 9. Terminal operations and reduction

### Matching and finding

`anyMatch`, `allMatch` and `noneMatch` take a predicate and return a `boolean`. They stop at the first element that
decides the result. For an empty stream `anyMatch` returns `false`, while `allMatch` and `noneMatch` return `true`,
because no element contradicts them.

```java
Stream<Integer> none = Stream.empty();
System.out.println(none.allMatch(n -> n > 100));
System.out.println(Stream.of(1, 2, 3).anyMatch(n -> n > 2));
System.out.println(Stream.of(1, 2, 3).noneMatch(n -> n > 2));
```

```output
true
true
false
```

`findFirst()` returns the first element as an `Optional`, and `findAny()` may return any element. In a sequential
stream `findAny` usually returns the first one, but this is not guaranteed; in a parallel stream it can be faster
than `findFirst`. Neither of them takes a predicate, so the condition goes into a `filter` before. If the element
found is `null`, both throw a `NullPointerException`.

### count, min, max and forEach

`count()` returns a `long`. `min(comparator)` and `max(comparator)` of a `Stream` always need a comparator and
return an `Optional`, which is empty for an empty stream. `forEach` returns nothing, so no operation can follow it.
`forEachOrdered` keeps the order of the stream even in a parallel stream, which `forEach` does not promise.

```java
List<String> words = List.of("fig", "banana", "kiwi");
System.out.println(words.stream().max(Comparator.comparingInt(String::length)).get());
System.out.println(words.stream().min(Comparator.naturalOrder()).get());
System.out.println(words.stream()
        .filter(w -> w.length() > 9).max(Comparator.naturalOrder()));
```

```output
banana
banana
Optional.empty
```

### reduce

`reduce` combines all elements into one value with a `BinaryOperator`. `reduce(identity, operator)` starts with the
identity and returns a plain value; for an empty stream it returns the identity. `reduce(operator)` has no start
value and returns an `Optional`, because the stream may be empty.

```java
List<Integer> numbers = List.of(4, 5, 6);
System.out.println(numbers.stream().reduce(0, Integer::sum));
System.out.println(numbers.stream().reduce(1, (a, b) -> a * b));
System.out.println(numbers.stream().reduce(Integer::max));
System.out.println(Stream.<Integer>empty().reduce(Integer::max));
```

```output
15
120
Optional[6]
Optional.empty
```

The operator of `reduce` must be associative, so that `(a op b) op c` equals `a op (b op c)`. The identity must not
change any value: 0 for a sum, 1 for a product, "" for joining text. Subtraction is not associative, so its result
in a parallel stream is unpredictable. A start value such as 10 for a sum is wrong too, because a parallel stream
may use it once for each part.

The third form, `reduce(identity, accumulator, combiner)`, is for a result of another type than the elements. The
combiner joins partial results and is needed for parallel streams. A `map` followed by a simple `reduce` is usually
easier to read.

```java
int letters = Stream.of("one", "three")
        .reduce(0, (sum, s) -> sum + s.length(), Integer::sum);
System.out.println(letters);
```

```output
8
```

### toList and toArray

`toList()`, a method of `Stream` since Java 16, returns an unmodifiable list and allows `null` elements.
`collect(Collectors.toList())` promises nothing about the type or whether the list can be changed; OpenJDK returns
an `ArrayList`. `Collectors.toUnmodifiableList()` throws a `NullPointerException` for `null` elements. If a
changeable list is needed, `Collectors.toCollection(ArrayList::new)` is the safe choice.

```java throws
List<Integer> numbers = Stream.of(3, 1, 2).toList();
numbers.add(4);      // UnsupportedOperationException
```

`toArray()` without an argument returns an `Object[]`. `toArray(String[]::new)` returns a `String[]`. If an element
does not fit the array type, `toArray` throws an `ArrayStoreException` at run time.

## 10. Collectors

### collect and simple collectors

`collect(collector)` is a terminal operation that gathers the elements in a container, such as a list, a map or a
string. The class `Collectors` offers ready-made collectors. `reduce` creates a new value in each step, whereas
`collect` changes one container, which is much cheaper for lists and long strings.

`Collectors.joining()` connects the elements of a stream of strings. The versions with arguments add a separator,
and a prefix and suffix. For an empty stream, `joining(", ", "[", "]")` returns `[]`. A `Stream<Integer>` has to be
mapped to strings first, otherwise the code does not compile.

```java
System.out.println(Stream.of("a", "b", "c").collect(Collectors.joining("-")));
System.out.println(Stream.of(1, 2).map(String::valueOf)
        .collect(Collectors.joining(", ", "[", "]")));
Set<Integer> set = Stream.of(3, 1, 3).collect(Collectors.toCollection(TreeSet::new));
System.out.println(set);
```

```output
a-b-c
[1, 2]
[1, 3]
```

### toMap

`Collectors.toMap(keyFunction, valueFunction)` creates a map. If two elements have the same key, it throws an
`IllegalStateException` with the message "Duplicate key ...". It does not overwrite the first value, as `Map.put`
would. The next code throws, because "ant" and "ape" both have the key 'a'.

```java throws
Stream.of("ant", "bee", "ape")
        .collect(Collectors.toMap(s -> s.charAt(0), s -> s));   // IllegalStateException
```

The third argument of `toMap` is a merge function that decides what happens with two values of the same key. The
fourth argument creates the map, which is useful to get a `TreeMap` or `LinkedHashMap`. With `(a, b) -> a` the
first value wins, with `(a, b) -> b` the last one.

```java
Map<Character, String> map = Stream.of("bee", "ant", "ape").collect(Collectors.toMap(
        s -> s.charAt(0), s -> s, (a, b) -> a + "+" + b, TreeMap::new));
System.out.println(map);
```

```output
{a=ant+ape, b=bee}
```

`Collectors.toMap` throws a `NullPointerException` if the value function returns `null`, although a `HashMap` could
store a `null` value. `Function.identity()` is often used as the value function when the element itself is the
value, for example `toMap(User::id, Function.identity())`.

### Numbers and statistics

`Collectors.counting()` returns a `Long`. `summingInt` returns an `Integer`, and `averagingInt` returns a `Double`,
which is 0.0 if there are no elements. `summarizingInt` calculates count, sum, minimum, average and maximum in one
pass. These collectors are mostly used inside `groupingBy`; for a whole stream `count()` or `mapToInt(...).sum()`
is shorter.

### teeing

`Collectors.teeing(c1, c2, merger)`, added in Java 12, sends every element to two collectors and combines both
results with a function. It gives two results in one pass, although a stream can be used only once.

```java
double average = Stream.of(4, 8, 9).collect(Collectors.teeing(
        Collectors.summingInt(n -> n), Collectors.counting(),
        (sum, count) -> (double) sum / count));
System.out.println(average);
```

```output
7.0
```

### Writing a collector

`Collector.of` builds a collector from a supplier that creates the container, an accumulator that adds one element,
a combiner that joins two containers, and an optional finisher that converts the container into the result. The
combiner is used only when a parallel stream has filled several containers.

```java
Collector<String, StringJoiner, String> csv = Collector.of(
        () -> new StringJoiner(";"), StringJoiner::add,
        StringJoiner::merge, StringJoiner::toString);
System.out.println(Stream.of("x", "y").collect(csv));
```

```output
x;y
```

## 11. Grouping and partitioning

### groupingBy

`Collectors.groupingBy(classifier)` creates a map from each result of the classifier to the list of the elements
with this result. Only groups with at least one element appear in the map. The kind of the map is not specified;
OpenJDK creates a `HashMap`, so the order of the keys is not reliable. A classifier that returns `null` causes a
`NullPointerException`.

The second argument of `groupingBy` is a downstream collector, which decides what is done with the elements of each
group. The version with three arguments has a supplier for the map in the middle.

```java
List<String> words = List.of("fig", "kiwi", "plum", "pea", "apple");
Map<Integer, List<String>> byLength = words.stream().collect(
        Collectors.groupingBy(String::length, TreeMap::new, Collectors.toList()));
Map<Integer, Long> howMany = words.stream().collect(
        Collectors.groupingBy(String::length, TreeMap::new, Collectors.counting()));
System.out.println(byLength);
System.out.println(howMany);
```

```output
{3=[fig, pea], 4=[kiwi, plum], 5=[apple]}
{3=2, 4=2, 5=1}
```

### Downstream collectors

`Collectors.mapping(function, downstream)` converts the elements of a group before they are collected.
`filtering(predicate, downstream)` drops elements inside the group, and `flatMapping` replaces an element by
several. `maxBy` and `minBy` return an `Optional` for each group. `collectingAndThen(downstream, function)` applies
a function to the finished result.

```java
record Employee(String name, String city, int salary) { }
List<Employee> staff = List.of(new Employee("Ana", "Rome", 50),
        new Employee("Ben", "Oslo", 40), new Employee("Cid", "Rome", 70));
Map<String, String> names = staff.stream().collect(Collectors.groupingBy(Employee::city,
        TreeMap::new, Collectors.mapping(Employee::name, Collectors.joining("/"))));
Map<String, Double> average = staff.stream().collect(Collectors.groupingBy(Employee::city,
        TreeMap::new, Collectors.averagingInt(Employee::salary)));
System.out.println(names);
System.out.println(average);
```

```output
{Oslo=Ben, Rome=Ana/Cid}
{Oslo=40.0, Rome=60.0}
```

`Collectors.filtering` and `Stream.filter` give different maps. A `filter` before `groupingBy` removes elements
before the groups exist, so a group can be missing completely. `filtering` as a downstream collector keeps the key
with an empty list.

```java
List<String> words = List.of("fig", "kiwi", "pea");
Map<Character, List<String>> before = words.stream().filter(w -> w.contains("i"))
        .collect(Collectors.groupingBy(
                w -> w.charAt(0), TreeMap::new, Collectors.toList()));
Map<Character, List<String>> inside = words.stream().collect(Collectors.groupingBy(
        w -> w.charAt(0), TreeMap::new,
        Collectors.filtering(w -> w.contains("i"), Collectors.toList())));
System.out.println(before);
System.out.println(inside);
```

```output
{f=[fig], k=[kiwi]}
{f=[fig], k=[kiwi], p=[]}
```

### partitioningBy

`Collectors.partitioningBy(predicate)` splits the elements into two groups with the keys `true` and `false`. Both
keys are always in the map, even if a group is empty. `groupingBy` with a function that returns a `Boolean` would
leave out an empty group, so `get(true)` could return `null` there.

```java
Map<Boolean, List<Integer>> parts = Stream.of(1, 3, 5)
        .collect(Collectors.partitioningBy(n -> n % 2 == 0));
Map<Boolean, List<Integer>> groups = Stream.of(1, 3, 5)
        .collect(Collectors.groupingBy(n -> n % 2 == 0));
System.out.println(parts + " " + groups);
```

```output
{false=[1, 3, 5], true=[]} {false=[1, 3, 5]}
```

### Sorting a map by its values

A map has no stream of its own and cannot be sorted by value directly. A stream of its entries can: `Map.Entry` has
the static methods `comparingByKey` and `comparingByValue`. The result has to be collected into a list or into a
`LinkedHashMap`, because a `HashMap` would lose the order again.

```java
Map<String, Integer> votes = Map.of("Ana", 7, "Ben", 12, "Cid", 9);
List<String> ranking = votes.entrySet().stream()
        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
        .map(Map.Entry::getKey)
        .toList();
System.out.println(ranking);
```

```output
[Ben, Cid, Ana]
```

The type arguments `<String, Integer>` before `comparingByValue` are necessary here. Because `reversed()` follows,
the compiler cannot infer the types from `sorted`, and the code would not compile without them.

## 12. Primitive streams

### IntStream, LongStream and DoubleStream

`IntStream`, `LongStream` and `DoubleStream` work with primitive values without boxing. There is no `CharStream`,
`ByteStream` or `FloatStream`. Primitive streams have number operations that a `Stream<Integer>` does not have:
`sum()`, `average()` and `summaryStatistics()`. Their `max()` and `min()` need no comparator.

`sum()` of an `IntStream` returns an `int`, which is 0 for an empty stream and can overflow without an exception.
`average()` returns an `OptionalDouble`, because an empty stream has no average. `max()` returns an `OptionalInt`,
whose value is read with `getAsInt()`.

```java
int[] numbers = {4, 8, 9};
System.out.println(IntStream.of(numbers).sum() + " " + IntStream.of(numbers).average());
System.out.println(IntStream.empty().sum() + " " + IntStream.empty().max());
System.out.println(IntStream.of(numbers).summaryStatistics().getMax());
```

```output
21 OptionalDouble[7.0]
0 OptionalInt.empty
9
```

### range and rangeClosed

`IntStream.range(a, b)` excludes the end `b`, and `IntStream.rangeClosed(a, b)` includes it. If the start is
greater than the end, both give an empty stream and no error; they never count down. `range(0, list.size())` is a
common replacement for an index loop.

```java
System.out.println(IntStream.range(1, 4).sum() + " " + IntStream.rangeClosed(1, 4).sum());
System.out.println(IntStream.range(4, 1).count());
List<String> names = List.of("Ana", "Ben");
IntStream.range(0, names.size())
        .forEach(i -> System.out.println(i + ": " + names.get(i)));
```

```output
6 10
0
0: Ana
1: Ben
```

### Converting between stream types

`mapToInt`, `mapToLong` and `mapToDouble` turn a `Stream` into a primitive stream. `boxed()` turns an `IntStream`
into a `Stream<Integer>`, and `mapToObj` maps each value to any object. `map` of an `IntStream` always gives an
`IntStream`, so its function has to return an `int`. The next code does not compile, because the function given to
`map` returns a `String`.

```java error
IntStream texts = IntStream.range(0, 3).map(i -> "n" + i);
```

An `IntStream` has no `toList()` method and no `collect(Collector)`. The numbers have to be boxed first:
`IntStream.range(0, 3).boxed().toList()`. Without boxing, `toArray()` returns an `int[]`.

`"abc".chars()` returns an `IntStream` and not a stream of characters, so printing its elements shows the numbers
97, 98 and 99. `mapToObj` with a cast to `char` gives the characters back.

```java
System.out.println("abc".chars().boxed().toList());
System.out.println("abc".chars().mapToObj(c -> (char) c).toList());
System.out.println(Stream.of("a", "bcd").mapToInt(String::length).sum());
```

```output
[97, 98, 99]
[a, b, c]
4
```

## 13. Optional

### Creating an Optional

An `Optional<T>` contains one value that is not `null`, or it is empty. It is meant as the return type of a method
that may have no result, so that the caller has to think about this case. `Optional.of(value)` throws a
`NullPointerException` if the value is `null`, `Optional.ofNullable(value)` returns an empty `Optional` for `null`,
and `Optional.empty()` returns an empty `Optional`.

`get()` returns the value and throws a `NoSuchElementException` if the `Optional` is empty. `orElseThrow()` without
an argument does exactly the same and has the clearer name. `orElseThrow(supplier)` throws the exception that the
supplier creates.

```java throws
Optional<String> name = Optional.ofNullable(null);
System.out.println(name.isPresent() + " " + name.isEmpty());   // false true
name.orElseThrow(() -> new IllegalArgumentException("no name"));
```

### orElse and orElseGet

`orElse(value)` and `orElseGet(supplier)` both return a replacement if the `Optional` is empty. The argument of
`orElse` is always evaluated, even if the value is present, because Java evaluates arguments before a call. The
supplier of `orElseGet` is called only if the `Optional` is empty. The difference matters if creating the
replacement is slow or has a side effect.

```java
static String load() {
    System.out.println("loading");
    return "default";
}
Optional<String> name = Optional.of("Ana");
System.out.println(name.orElse(load()));
System.out.println(name.orElseGet(() -> load()));
```

```output
loading
Ana
Ana
```

### map, flatMap and filter

`Optional.map(function)` applies the function to the value if there is one, and wraps the result in an `Optional`.
If the function returns `null`, the result is an empty `Optional`. `flatMap` is used when the function itself
returns an `Optional`; `map` would give an `Optional<Optional<T>>`. `filter(predicate)` keeps the value only if the
predicate accepts it.

```java
record User(String name, Optional<String> email) { }
Optional<User> user = Optional.of(new User("Ana", Optional.of("ana@example.org")));
System.out.println(user.map(User::email));
System.out.println(user.flatMap(User::email));
System.out.println(user.map(User::name).filter(n -> n.startsWith("B")).orElse("nobody"));
```

```output
Optional[Optional[ana@example.org]]
Optional[ana@example.org]
nobody
```

### Acting on a value

`ifPresent(action)` runs the action only if there is a value. `ifPresentOrElse(action, emptyAction)`, added in Java
9, has a second action for the empty case. `or(supplier)` returns the same `Optional` if it has a value, otherwise
the `Optional` from the supplier. `stream()` gives a stream with one element or none, so
`flatMap(Optional::stream)` removes the empty ones from a stream of `Optional` objects.

```java
Optional<Integer> empty = Optional.empty();
empty.ifPresentOrElse(n -> System.out.println("value " + n),
        () -> System.out.println("none"));
System.out.println(empty.or(() -> Optional.of(5)).get());
System.out.println(Stream.of(Optional.of(1), empty, Optional.of(3))
        .flatMap(Optional::stream).toList());
```

```output
none
5
[1, 3]
```

### Misuse of Optional

- Calling `get()` without checking is no better than using `null`; it only replaces the `NullPointerException` by a
  `NoSuchElementException`.
- A method with the return type `Optional` must never return `null`, because the caller will call a method on the
  result.
- A method that returns a list should return an empty list, and not an `Optional<List<T>>`.
- `Optional` is not meant for fields and parameters. `Optional` does not implement `Serializable`, and an
  `Optional` parameter can still be `null`.
- Two `Optional` objects should be compared with `equals`, which compares the values. `==` is unreliable, because
  `Optional` is a value-based class.

`if (name.isPresent()) return name.get(); else return "none";` is correct but long. `return name.orElse("none");`
does the same. For numbers, `OptionalInt`, `OptionalLong` and `OptionalDouble` avoid boxing, but they have no
`map`, `flatMap` or `filter`.

## 14. Side effects, parallel streams and exceptions

### Avoiding side effects

The functions passed to a stream should not change anything outside of the stream. Adding to an external list in
`forEach` works in a sequential stream, but in a parallel stream several threads would change the same `ArrayList`,
which can lose elements or throw an exception. `toList()` or `collect` gives the right result in both cases.

```java
List<Integer> squares = IntStream.rangeClosed(1, 1000).parallel()
        .mapToObj(n -> n * n)
        .toList();
System.out.println(squares.size() + " " + squares.getFirst() + " " + squares.getLast());
```

```output
1000 1 1000000
```

The list made by the parallel stream is complete and in the right order, although several threads can do the work.
Collecting keeps the encounter order of the source. Only the order in which the lambdas are executed is not fixed
in a parallel stream.

### Encounter order

The encounter order is the order in which a source hands out its elements. A stream of a `List` or an array is
ordered, a stream of a `HashSet` is not. `sorted()` creates an order. `unordered()` drops the promise of an order
and does not shuffle anything; it can make `distinct` or `limit` faster in a parallel stream.

### Parallel streams

`collection.parallelStream()` and `stream.parallel()` create a parallel stream. The work is split into parts, which
run by default in the common `ForkJoinPool` together with the calling thread. The last call of `parallel()` or
`sequential()` decides for the whole pipeline; it is not possible to run only one operation in parallel.

A parallel stream is worth trying for many elements, expensive independent functions and a source that is easy to
split, such as an `ArrayList`, an array or `IntStream.range`. A `LinkedList` and `Stream.iterate` split badly. For
small amounts of data a parallel stream is usually slower, because splitting and joining cost more than they save.
Blocking calls, such as network requests, are a bad fit, because all parallel streams of the program normally share
the same pool.

### Checked exceptions in lambdas

The methods of `Function`, `Consumer`, `Predicate` and `Supplier` declare no checked exceptions. A lambda for one
of them must not throw a checked exception. The next code does not compile, because `Files.readString` can throw an
`IOException`. A `try` block around the whole stream does not help, because the exception has to be handled inside
the lambda.

```java error
List<Path> paths = List.of(Path.of("a.txt"));
List<String> texts = paths.stream().map(p -> Files.readString(p)).toList();
```

The usual solution catches the checked exception inside the lambda and throws an unchecked one, such as
`UncheckedIOException`, with the original as the cause. A small helper method keeps the pipeline readable. An own
functional interface whose method declares `throws Exception` also works, but not for the operations of `Stream`,
which expect the interfaces of the JDK.

```java
static String read(Path path) {
    try {
        return Files.readString(path);
    } catch (IOException e) {
        throw new UncheckedIOException(e);
    }
}
try {
    Stream.of(Path.of("missing.txt")).map(p -> read(p)).toList();
} catch (UncheckedIOException e) {
    System.out.println(e.getCause().getClass().getSimpleName());
}
```

```output
NoSuchFileException
```

An unchecked exception in a lambda ends the whole pipeline. The terminal operation throws it to its caller, and
there is no partial result. In a sequential stream the remaining elements are not processed.

### Stream or loop

A stream fits well when elements are filtered, converted and collected. A classic loop is better when several local
variables have to be changed, when the loop should be left with `break` or the whole method with `return`, or when
a checked exception should reach the caller. A `return` inside the lambda of `forEach` ends only the call for the
current element, like `continue` in a loop.

```java
List.of(1, 2, 3).forEach(n -> {
    if (n == 2) return;
    System.out.println("element " + n);
});
```

```output
element 1
element 3
```
