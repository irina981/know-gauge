---
title: Generics
pdf: Java Guide - 06 Generics.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Generics

This chapter explains how classes, interfaces and methods get type parameters, how the compiler uses them to find
mistakes, how wildcards make a method usable for more types, and what type erasure means for a running program.

**In this chapter:**

- Why generics exist
- Generic classes and interfaces
- Generic methods
- Type inference and the diamond
- Bounded type parameters
- Invariance and inheritance
- Wildcards
- PECS and wildcard capture
- Type erasure
- Bridge methods and name clashes
- Raw types, unchecked warnings and heap pollution
- Generic arrays and varargs
- Class objects as type tokens
- Recursive bounds, API design and typical mistakes

## 1. Why generics exist

### The problem without type parameters

Generics came with Java 5. Before that, a collection stored plain `Object` references. A program could put a
`String` and an `Integer` into the same list without any complaint from the compiler, and it had to cast each
element when reading. A wrong element was found only at run time, as a `ClassCastException` at the place of the
cast, often far away from the line that had added the element.

The following code uses `Object` as the element type in the old way. It compiles, prints the first name in upper
case, and then throws a `ClassCastException` for the number.

```java throws
List<Object> names = new ArrayList<>();
names.add("Ana");
names.add(42);
for (Object o : names) {
    String name = (String) o;
    System.out.println(name.toUpperCase());
}
```

### What the compiler checks

With generics the element type is part of the declaration. For a `List<String>` the compiler accepts only strings
in `add`, and `get` returns a `String` without a cast. The mistake from the old style becomes a compile error. The
next code doesn't compile; `javac` reports "incompatible types: int cannot be converted to String".

```java error
List<String> names = new ArrayList<>();
names.add("Ana");
names.add(42);
```

Generics have three practical advantages. Errors are found at compile time instead of at run time. Casts disappear
from the source code. And the declaration documents itself: a return type `Map<String, List<Order>>` says more than
`Map`. Generics don't make a program faster, because the compiler still inserts the necessary casts into the
bytecode.

### Generics and Object

A type parameter is not the same as `Object`. A method `Object first(List<Object> list)` accepts only a
`List<Object>`, and its caller gets an `Object`. A method `<T> T first(List<T> list)` accepts a list with any
element type and returns exactly this type. The type parameter *connects* the type of the argument with the type of
the result, and this connection is what `Object` can't express.

## 2. Generic classes and interfaces

### Declaring a generic class

A generic class lists its type parameters in angle brackets after its name. Inside the class, a type parameter can
be used like a normal type for fields, parameters, return types and local variables. In the class `Box<T>` below,
`T` is the *type parameter*. In `Box<String>`, `String` is the *type argument*, and `Box<String>` is called a
*parameterized type*.

```java
class Box<T> {
    private T value;

    Box(T value) { this.value = value; }

    T get() { return value; }

    void set(T value) { this.value = value; }
}

Box<String> box = new Box<>("tea");
box.set("coffee");
int length = box.get().length();
System.out.println(length);
```
```output
6
```

The constructor of a generic class is declared without the angle brackets: `Box(T value)` and not `Box<T>(T
value)`. The brackets appear again when an object is created, as in `new Box<String>("tea")` or `new Box<>("tea")`.

### Names of type parameters

Type parameters are named by convention with a single capital letter: `T` for a type, `E` for an element, `K` and
`V` for the key and value of a map, `R` for a result and `N` for a number. The compiler accepts every valid
identifier, so `class Box<Item>` compiles as well. Long names are easily mistaken for real classes, though. `class
Box<String>` even compiles and declares a type parameter called `String` that hides `java.lang.String` inside the
class.

### Several type parameters and generic records

A type can have several type parameters, separated by commas. Records and interfaces can be generic too; an enum
can't. The record `Pair` below has two independent parameters. The method `swap` returns a pair with the parameters
in the opposite order.

```java
record Pair<A, B>(A first, B second) {
    Pair<B, A> swap() {
        return new Pair<>(second, first);
    }
}

Pair<String, Integer> age = new Pair<>("Mila", 31);
Pair<Integer, String> swapped = age.swap();
System.out.println(swapped);
```
```output
Pair[first=31, second=Mila]
```

### Implementing a generic interface

A class has two ways to implement a generic interface. It can fix the type argument, as in `class LengthComparator
implements Comparator<String>`; the class itself is then not generic. Or it can stay generic and pass its own
parameter on, as in `class ArrayStack<E> implements Stack<E>`.

A class can't implement the same generic interface twice with different type arguments. `class Both implements
Comparable<String>, Comparable<Integer>` is a compile error, because after erasure there is only one interface
`Comparable`. The restriction also covers inherited interfaces: if a class implements `Comparable<Animal>`, its
subclass can't additionally implement `Comparable<Dog>`.

### Static members can't use the type parameter

The type parameter of a class belongs to its instances. Static fields, static methods and static nested classes
exist once for all parameterizations, so they can't use it. The following class doesn't compile; the message is
"non-static type variable T cannot be referenced from a static context".

```java error
class Cache<T> {
    static T last;
}
```

A static field with a normal type, for example a counter, is shared by all parameterizations. `Cache<String>` and
`Cache<Integer>` are the same class at run time and therefore increase the same static counter. An inner
(non-static) class can use the type parameter of the outer class, while a static nested class has to declare its
own.

### Only reference types as type arguments

A type argument has to be a reference type. `List<int>` doesn't compile ("unexpected type, required: reference,
found: int"); the wrapper type is used instead: `List<Integer>`. Boxing and unboxing happen automatically, but
every element is an object, which costs memory and time in large collections. An array type is a reference type, so
`List<int[]>` is allowed.

For this reason the JDK has special types for primitives beside the generic ones, for example `IntFunction` and
`IntPredicate` beside `Function` and `Predicate`. They avoid boxing.

## 3. Generic methods

### Where the type parameter is declared

A generic method declares its own type parameters directly before the return type, after the modifiers. Such a
method can be static or not, and its class doesn't have to be generic. In `static <T> T last(List<T> list)`, the
`<T>` is the declaration, and the following `T` is the return type.

```java
<T> T last(List<T> list) {
    return list.get(list.size() - 1);
}

String word = last(List.of("a", "b", "c"));
Integer number = last(List.of(1, 2, 3));
System.out.println(word + number);
```
```output
c3
```

If the declaration `<T>` is missing, the compiler looks for a class with the name `T` and reports "cannot find
symbol". This is a frequent mistake with generic methods. Whether a method is generic depends only on this
declaration: `T get()` in a class `Box<T>` uses the parameter of the class and is not a generic method.

### Explicit type arguments

The compiler normally finds the type arguments of a call by itself. They can also be written explicitly between the
dot and the method name: `List.<Number>of(1, 2.5)`. An explicit type argument always needs something before the
dot. For a method of the same class this is `this` or the class name; `<String>last(list)` alone is a syntax error.

```java
List<Number> numbers = List.<Number>of(1, 2.5);
System.out.println(numbers);
System.out.println(Collections.<String>emptyList().size());
```
```output
[1, 2.5]
0
```

### A method parameter that hides the class parameter

A generic method in a generic class should not reuse the name of the class parameter. In the class below, the
method `echo` declares a new `T`, which has nothing to do with the `T` of the class. The code compiles, and a
`Holder<String>` accepts an `Integer` in `echo`, which is hardly what the author wanted. Without the second `<T>`,
the call with `5` would be an error.

```java
class Holder<T> {
    <T> T echo(T value) {
        return value;
    }
}

Holder<String> holder = new Holder<>();
Integer result = holder.echo(5);
System.out.println(result);
```
```output
5
```

### When a method should be generic

A method needs a type parameter if the parameter connects at least two places in the signature: two arguments, or
an argument and the result. A type parameter that appears only once can nearly always be replaced by a wildcard.
`static <T> void printAll(List<T> list)` can be written more simply as `static void printAll(List<?> list)`.

A constructor can declare its own type parameters as well, for example `<T extends Number> Meter(T value)` in a
class `Meter` that is not generic. This is legal but rare, because the class can't remember the type `T` in a field
type.

## 4. Type inference and the diamond

### The diamond operator

The *diamond* `<>` (Java 7) tells the compiler to infer the type arguments of a constructor call. In `Map<String,
List<Integer>> map = new HashMap<>()` the arguments come from the declared type on the left. The diamond is not the
same as leaving the brackets out: `new HashMap()` creates a raw type and causes an unchecked warning.

Since Java 9 the diamond can also be used with an anonymous class, as long as the inferred type can be written in
Java source code. In the example, the compiler infers `Comparator<String>` from the variable.

```java
Comparator<String> byLength = new Comparator<>() {
    @Override
    public int compare(String a, String b) {
        return Integer.compare(a.length(), b.length());
    }
};
System.out.println(byLength.compare("tea", "coffee"));
```
```output
-1
```

### var together with the diamond

`var` takes the type from the right side, and the diamond takes it from the left side. If both are used and the
constructor has no arguments that help, no information remains, and the compiler infers `Object`. `var list = new
ArrayList<>()` is therefore an `ArrayList<Object>`. Every element can be added, but the following assignment to a
`String` doesn't compile.

```java error
var list = new ArrayList<>();
list.add("a");
String first = list.get(0);
```

With `var list = new ArrayList<String>()` the type is `ArrayList<String>`. The combination of `var` and the diamond
is fine if the constructor arguments contain the type: `var copy = new ArrayList<>(List.of("a"))` is an
`ArrayList<String>`.

### Target typing

The compiler infers type arguments from the method arguments and also from the *target type*, the type that the
context expects. The method `List.of()` has no arguments, so in `List<String> names = List.of()` only the target
tells the compiler that `E` is `String`. Since Java 8 this works for a method argument too: a method with a
`List<String>` parameter can be called with `List.of()` directly.

Target typing doesn't work through a chain of calls. In `List.of().get(0)`, the call `List.of()` is not the thing
that is assigned but the receiver of the next call. The compiler infers `List<Object>` for it, and an explicit
argument such as `List.<String>of()` is needed if another type is wanted.

### Finding a common type

If the arguments of a call have different types, the compiler looks for the most specific common supertype. For
`List.of(1, 2.5)` this type contains `Number` and `Comparable`, because `Integer` and `Double` share both. The
result can be assigned to a `List<Number>`, since in that case the target type decides. With `var`, the list has a
complicated type that can't be written down in source code, but methods of `Number` can be called on its elements.

```java
var mixed = List.of(1, 2.5);
double sum = 0;
for (var n : mixed) {
    sum += n.doubleValue();
}
System.out.println(sum);
```
```output
3.5
```

The inference of a common type can hide a mistake. A method `static <T> boolean same(T a, T b)` looks as if it
required two arguments of one type. The call `same("1", 1)` compiles nevertheless, because `T` can be inferred as a
common supertype of `String` and `Integer`.

## 5. Bounded type parameters

### An upper bound

A type parameter without a bound can stand for any reference type, so inside the class only the methods of `Object`
are available. An *upper bound* limits the allowed types and makes more methods usable. In `<T extends Number>`,
every type argument has to be `Number` or a subclass, and the code can call `doubleValue()` on a `T`.

```java
<T extends Number> double sum(List<T> values) {
    double total = 0;
    for (T value : values) {
        total += value.doubleValue();
    }
    return total;
}

System.out.println(sum(List.of(1, 2, 3)));
System.out.println(sum(List.of(0.5, 0.25)));
```
```output
6.0
0.75
```

The keyword is `extends` for classes and for interfaces. `<T implements Comparable<T>>` is a syntax error. The
bound is inclusive: for `<T extends Number>`, the type argument `Number` itself is allowed. A type argument outside
the limit is rejected, for example `Range<String>` for a class `Range<T extends Number>`, with the message "type
argument String is not within bounds of type-variable T".

### Several bounds

A type parameter can have several bounds, joined with `&`. The type argument has to satisfy all of them, and the
code can use the methods of every bound. At most one of the bounds may be a class, and this class has to come
first. With `<T extends Comparable<T> & Number>` the compiler reports "interface expected here", because `Number`
is a class.

```java
<T extends Number & Comparable<T>> String describe(T a, T b) {
    String relation = a.compareTo(b) > 0 ? "greater" : "not greater";
    return a.intValue() + " is " + relation;
}

System.out.println(describe(7, 3));
System.out.println(describe(1.5, 2.5));
```
```output
7 is greater
1 is not greater
```

A bound can also be another type parameter. In `static <T, S extends T> void addTo(List<T> target, S element)`, the
type `S` must be `T` or a subtype of it. A type variable used as a bound can't be combined with further bounds, so
`<T, S extends T & Runnable>` doesn't compile.

### No lower bound for type parameters

A type parameter can only have an upper bound. `<T super Integer>` is a syntax error. The keyword `super` is
allowed only with a wildcard, as in `List<? super Integer>`. This is one of the differences between type parameters
and wildcards; the other is that a wildcard can have only one bound, while a type parameter can have several.

| Feature | Type parameter `T` | Wildcard `?` |
|---|---|---|
| Upper bound with `extends` | Yes, several with `&` | Yes, exactly one |
| Lower bound with `super` | No | Yes, exactly one |
| Can be named again in the signature or body | Yes | No |
| Place | Declaration of a class or method | Type argument, for example `List<?>` |

## 6. Invariance and inheritance

### List of Integer is not a List of Number

`Integer` is a subclass of `Number`, but `List<Integer>` is not a subtype of `List<Number>`. Generic types are
*invariant*: two parameterizations with different type arguments have no subtype relation, whatever the relation
between the arguments is. The following assignment doesn't compile.

```java error
List<Integer> integers = new ArrayList<>(List.of(1, 2));
List<Number> numbers = integers;
```

The reason for invariance is safety. If the assignment were allowed, `numbers.add(2.5)` would put a `Double` into
the list that the variable `integers` still sees as a `List<Integer>`. Later, `integers.get(2)` would return an
object that is not an `Integer`. The compiler prevents this at the first step.

### Arrays are covariant

Arrays follow the opposite rule: `Integer[]` is a subtype of `Number[]`. This is called *covariance*. An array
knows its element type at run time and checks every store operation. Storing a wrong object compiles but throws an
`ArrayStoreException`. The list variant of the same mistake is found by the compiler, the array variant only at run
time.

```java
Number[] numbers = new Integer[] {1, 2};
try {
    numbers[0] = 2.5;
} catch (ArrayStoreException e) {
    System.out.println("wrong type: " + e.getMessage());
}
```
```output
wrong type: java.lang.Double
```

### Inheritance with the same type argument

Subtyping works between generic types if the type argument stays the same. `ArrayList<E>` implements `List<E>`, and
`List<E>` is a `Collection<E>`. Therefore an `ArrayList<String>` is a `List<String>` and a `Collection<String>`,
but never a `List<Object>`. The rule can be put in one sentence: the outer type may become more general, the type
argument may not.

A `List<Number>` can still contain integers and doubles. `numbers.add(1)` and `numbers.add(2.5)` both compile,
because an `Integer` and a `Double` are numbers. Invariance concerns the type of the whole list, not the elements
that it accepts.

### Extending a generic class

A subclass can fix the type argument of its superclass, pass on its own parameter or add new ones. `class Names
extends ArrayList<String>` is not generic, and its `get` method returns `String`. `class Labeled<T> extends Box<T>`
is generic, and `class Tagged<T, X> extends Box<T>` adds a parameter for its own use.

```java
class Repository<T, K> {
    private final Map<K, T> items = new TreeMap<>();

    void save(K key, T item) { items.put(key, item); }

    T find(K key) { return items.get(key); }
}

class CityRepository extends Repository<String, Integer> {
}

CityRepository cities = new CityRepository();
cities.save(11000, "Belgrade");
String city = cities.find(11000);
System.out.println(city);
```
```output
Belgrade
```

`CityRepository` fixes both parameters, so its method `find` takes an `Integer` and returns a `String` without a
cast. When a subclass overrides a method of a generic superclass, it uses the concrete types: `@Override String
find(Integer key)`.

## 7. Wildcards

### Three kinds of wildcards

A wildcard `?` stands for an unknown type argument. It makes a parameter type flexible although generic types are
invariant. There are three forms. `List<?>` is unbounded and matches a list of any type. `List<? extends Number>`
matches a list of `Number` or a subtype. `List<? super Integer>` matches a list of `Integer` or a supertype, for
example `List<Integer>`, `List<Number>`, `List<Object>` and also `List<Comparable<Integer>>`.

| Type | Reading gives | `add` accepts |
|---|---|---|
| `List<Number>` | `Number` | Every `Number` |
| `List<? extends Number>` | `Number` | Only `null` |
| `List<? super Integer>` | `Object` | Every `Integer` |
| `List<?>` | `Object` | Only `null` |

### Upper bounded wildcards

A parameter `List<? extends Number>` accepts a `List<Integer>`, a `List<Double>` and a `List<Number>`. Whatever the
real type is, each element is at least a `Number`, so reading is safe. The method below works for both lists, while
a parameter of the type `List<Number>` would reject both.

```java
double average(List<? extends Number> values) {
    double sum = 0;
    for (Number n : values) {
        sum += n.doubleValue();
    }
    return sum / values.size();
}

List<Integer> points = List.of(4, 5);
List<Double> prices = List.of(1.5, 2.5);
System.out.println(average(points) + " " + average(prices));
```
```output
4.5 2.0
```

Adding to a `List<? extends Number>` is not possible. The list could be a `List<Double>`, so an `Integer` might be
wrong, and the compiler can't know. Even a `Number` is rejected. The only value that can be added is `null`,
because `null` belongs to every reference type. This code doesn't compile:

```java error
List<? extends Number> values = new ArrayList<Integer>();
values.add(5);
```

> Note: A `List<? extends Number>` is not read-only. Methods that don't take an element as a parameter still work,
> for example `clear()`, `remove(0)` and `Collections.reverse(values)`.

### Lower bounded wildcards

A parameter `List<? super Integer>` promises that the list can hold integers. Adding an `Integer` is always safe,
since every matching list has `Integer` or a supertype as its element type. Reading gives only `Object`, because
the list may be a `List<Object>` with strings in it.

```java
void addNumbers(List<? super Integer> target) {
    for (int i = 1; i <= 3; i++) {
        target.add(i);
    }
}

List<Number> numbers = new ArrayList<>(List.of(0.5));
List<Object> objects = new ArrayList<>(List.of("start"));
addNumbers(numbers);
addNumbers(objects);
System.out.println(numbers + " " + objects);
```
```output
[0.5, 1, 2, 3] [start, 1, 2, 3]
```

A `List<? super Integer>` accepts an `Integer` in `add`, but not a `Number`. The unknown element type may be
`Integer` itself, and then a `Number` would be too general. The word `super` describes the type of the list, not
the type of the objects that can be added.

### Unbounded wildcards

`List<?>` fits when the code doesn't care about the element type, because it only uses methods such as `size()`,
`isEmpty()` or `Object.toString()`. `List<?>` is different from `List<Object>`: a `List<String>` can be passed to a
`List<?>` parameter, but not to a `List<Object>` parameter. On the other hand, any object can be added to a
`List<Object>`, but none to a `List<?>`.

### Where wildcards are not allowed

A wildcard can't be the type argument of an object creation or of a supertype. `new ArrayList<?>()` and `class A
implements List<?>` don't compile. A nested wildcard is fine: `new ArrayList<List<?>>()` creates a list whose
elements are lists of unknown types. A `List<List<String>>` is still not a `List<List<?>>`, because invariance
applies on the outer level; the matching type is `List<? extends List<?>>`.

## 8. PECS and wildcard capture

### Producer extends, consumer super

*PECS* is a rule for choosing a wildcard: *producer extends, consumer super*. If a method only reads values of type
`T` from a parameter, the parameter is a producer and gets `? extends T`. If the method only puts values of type
`T` into it, the parameter is a consumer and gets `? super T`. If the method does both, the parameter should have
the exact type `T` without a wildcard.

The method `copy` below uses both forms. The source produces elements, and the target consumes them. Without
wildcards, the types of the two lists would have to be equal, and the call with a `List<Integer>` and a
`List<Number>` would not compile.

```java
<T> void copy(List<? extends T> source, List<? super T> target) {
    for (T item : source) {
        target.add(item);
    }
}

List<Integer> integers = List.of(1, 2);
List<Number> numbers = new ArrayList<>(List.of(0.5));
copy(integers, numbers);
System.out.println(numbers);
```
```output
[0.5, 1, 2]
```

### Functional interfaces as producers and consumers

The rule also applies to function objects. A `Predicate<T>` and a `Comparator<T>` take values of type `T`, so they
are consumers and should be declared with `? super T`. A `Supplier<T>` returns values, so it is a producer:
`Supplier<? extends T>`. A `Function` has both sides, which gives the typical form `Function<? super T, ? extends
R>`.

The benefit is reuse. The method `count` accepts a `Predicate<Object>` for a list of strings, because a test that
works for every object also works for strings. With the parameter type `Predicate<T>` the same call would not
compile, because the list requires `String` for `T` and the predicate requires `Object`.

```java
<T> int count(List<T> items, Predicate<? super T> test) {
    int n = 0;
    for (T item : items) {
        if (test.test(item)) n++;
    }
    return n;
}

Predicate<Object> hasShortText = o -> o.toString().length() < 4;
List<String> words = List.of("tea", "coffee", "ice");
System.out.println(count(words, hasShortText));
```
```output
2
```

### No wildcards in return types

A return type should normally have no wildcard. A method that returns `List<? extends Number>` forces every caller
to work with this restricted type, and the caller can't add anything to the result. A wildcard in a parameter gives
the caller more freedom; a wildcard in a return type takes freedom away. `Class<?>` is a common exception, because
the exact type is often really unknown.

### Wildcard capture

When the compiler works with an expression of the type `List<?>`, it replaces the wildcard by a fresh, nameless
type variable. This is called *capture conversion*, and error messages show the variable as `CAP#1`. Each use of a
wildcard variable is captured separately. Therefore the compiler can't see that the value from `list.get(0)` fits
into the same list, and this method doesn't compile:

```java error
void duplicateFirst(List<?> list) {
    list.set(1, list.get(0));
}
```

A private helper method with a type parameter solves the problem. When `duplicateFirst` calls the helper, the
captured type gets the name `T`. Inside the helper, `get` returns a `T` and `set` expects a `T`. The public method
keeps its simple signature with the wildcard.

```java
void duplicateFirst(List<?> list) {
    duplicateHelper(list);
}

<T> void duplicateHelper(List<T> list) {
    list.set(1, list.get(0));
}

List<String> letters = new ArrayList<>(List.of("a", "b"));
duplicateFirst(letters);
System.out.println(letters);
```
```output
[a, a]
```

Capture works only for one unknown type at the top level of a type. A `List<List<?>>` can't be passed to a method
`<T> void m(List<List<T>> lists)`, because every inner list may have a different element type and no single `T`
fits all of them.

## 9. Type erasure

### What the compiler removes

Generics are mainly a compile-time feature. The compiler checks the types and then removes the type parameters from
the code. This is called *type erasure*. A type parameter without a bound is replaced by `Object`, and one with
bounds by its first bound. `List<String>` becomes `List`. Where a caller expects the concrete type, the compiler
inserts a cast.

| Source code | After erasure |
|---|---|
| `T value` in `class Box<T>` | `Object value` |
| `T value` in `class Range<T extends Number>` | `Number value` |
| `T value` with `T extends Object & Comparable<T>` | `Object value` |
| `List<String> names` | `List names` |
| `T[] items` | `Object[] items` |
| `String s = box.get();` | `String s = (String) box.get();` |

Erasure was chosen for compatibility: code from before Java 5 and generic code can work together, and there is only
one class `ArrayList` for all element types. Two lists with different type arguments therefore have the same class
object at run time.

```java
List<String> texts = new ArrayList<>();
List<Integer> numbers = new ArrayList<>();
System.out.println(texts.getClass() == numbers.getClass());
System.out.println(texts.equals(numbers));
```
```output
true
true
```

The comparison `texts.equals(numbers)` returns `true` too. `List.equals` compares only the elements, and two empty
lists are equal, whatever their declared element types are.

### No instanceof with a type argument

A test such as `object instanceof List<String>` doesn't compile if `object` has the type `Object`, because the
running program can't see the element type. `object instanceof List<?>` and `object instanceof List` are allowed.
Since Java 16, `instanceof` accepts a type argument if the compiler can prove it from the static type: for a
variable `Collection<String> c`, the test `c instanceof List<String>` compiles.

```java
String kind(Collection<String> c) {
    return c instanceof List<String> list ? "list, first " + list.get(0) : "other";
}

System.out.println(kind(List.of("x", "y")));
System.out.println(kind(Set.of("x")));
```
```output
list, first x
other
```

### No new T() and no T.class

Inside a generic class, `new T()` doesn't compile. After erasure the program doesn't know which class `T` stands
for, and nothing guarantees that this class has a constructor without parameters. `T.class` is not possible either
("cannot select from a type variable"), nor is `List<String>.class`; there is only `List.class`. The usual solution
is to let the caller pass a `Supplier<T>`.

```java
class Pool<T> {
    private final Supplier<T> factory;
    private final Deque<T> free = new ArrayDeque<>();

    Pool(Supplier<T> factory) { this.factory = factory; }

    T take() { return free.isEmpty() ? factory.get() : free.pop(); }

    void giveBack(T item) { free.push(item); }
}

Pool<StringBuilder> pool = new Pool<>(StringBuilder::new);
StringBuilder sb = pool.take();
pool.giveBack(sb);
System.out.println(sb == pool.take());
```
```output
true
```

### Generics and exceptions

The JVM chooses a `catch` clause by the class of the exception, which it knows only in the erased form. A generic
class therefore can't extend `Throwable`, and `catch (T e)` with a type parameter doesn't compile. A type parameter
in a `throws` clause is allowed. In the interface `Task`, each implementation decides which checked exception its
method may throw, and with `RuntimeException` as the type argument the caller needs no `try`.

```java
interface Task<X extends Exception> {
    void run() throws X;
}

Task<RuntimeException> safe = () -> System.out.println("no try needed");
safe.run();
```
```output
no try needed
```

### What survives erasure

Not every trace of generics is lost. The class file keeps the declared generic types of classes, fields, methods
and parameters as extra information, and reflection can read them with methods such as `Field.getGenericType()`.
What is missing is the type argument of an individual object: nothing in an `ArrayList` object says that it was
created as `new ArrayList<String>()`.

```java
class Team {
    List<String> members = new ArrayList<>();
}

Field field = Team.class.getDeclaredField("members");
System.out.println(field.getType());
System.out.println(field.getGenericType());
```
```output
interface java.util.List
java.util.List<java.lang.String>
```

JSON libraries use this fact to read generic types. They ask for an anonymous subclass such as `new
TypeRef<List<Order>>() {}`. The type argument is part of the declaration of the superclass, so it is stored in the
class file, and `getClass().getGenericSuperclass()` returns it.

## 10. Bridge methods and name clashes

### Why bridge methods exist

After erasure, the method `set(T value)` of a class `Box<T>` has the parameter type `Object`. A subclass `TextBox
extends Box<String>` overrides it with `set(String value)`. For the JVM, these are two methods with different
signatures, and the call `box.set(...)` through a `Box` variable would miss the method of the subclass. The
compiler repairs this with a *bridge method*: it adds a hidden method `set(Object)` to `TextBox`, which casts its
argument to `String` and calls `set(String)`.

```java
class Box<T> {
    void set(T value) { }
}

class TextBox extends Box<String> {
    @Override
    void set(String value) { }
}

Stream.of(TextBox.class.getDeclaredMethods())
        .map(m -> m.getParameterTypes()[0].getSimpleName() + " bridge=" + m.isBridge())
        .sorted()
        .forEach(System.out::println);
```
```output
Object bridge=true
String bridge=false
```

Every class that implements `Comparable<Person>` with `compareTo(Person other)` has a bridge method
`compareTo(Object)`. Bridge methods also appear without generics when an overriding method has a more specific
(covariant) return type. They are visible in reflection and sometimes in a stack trace, but source code can't call
them directly.

### A ClassCastException in a line without a cast

A bridge method can fail. If the raw type `Box` is used to call `set(5)` on a `TextBox`, the code compiles with an
unchecked warning. At run time the bridge method tries to cast the `Integer` to `String` and throws a
`ClassCastException`. The stack trace points to the class `TextBox`, although no cast is written there. This
example throws:

```java throws
class Box<T> {
    void set(T value) { }
}

class TextBox extends Box<String> {
    @Override
    void set(String value) { System.out.println(value.length()); }
}

Box raw = new TextBox();
raw.set(5);
```

### Overloads with the same erasure

Two methods in one class can't differ only in the type arguments of their parameters. After erasure, both methods
of the following class would be `print(List)`. The class doesn't compile, and the message is "name clash: ... have
the same erasure". Different method names, such as `printNames` and `printNumbers`, solve the problem.

```java error
class Printer {
    void print(List<String> names) { }

    void print(List<Integer> numbers) { }
}
```

The same clash can happen between a class and its superclass. If the superclass has `print(List<String>)` and the
subclass declares `print(List<Integer>)`, the second method neither overrides nor overloads the first, and the
compiler rejects it. A method `boolean equals(T other)` in a class `Box<T>` is an error for the same reason: its
erasure is `equals(Object)`, but it doesn't override the method of `Object`.

## 11. Raw types, unchecked warnings and heap pollution

### What a raw type is

A *raw type* is a generic type used without type arguments, for example `List` instead of `List<String>`. Raw types
exist only for old code. With a raw type, the compiler treats the members in their erased form: `get` returns
`Object`, and `add` accepts everything with an unchecked warning. A class that is not generic, such as `String`,
has no raw type.

A raw type switches off *all* generics in the instance methods and fields of the class, also those that have
nothing to do with the missing argument. If a class `Order<T>` has a method `List<String> notes()`, a call through
the raw type `Order` returns the raw type `List`. The loop in this code doesn't compile, because the elements have
the type `Object`.

```java error
class Order<T> {
    List<String> notes() { return List.of("gift"); }
}

Order order = new Order();
for (String note : order.notes()) {
    System.out.println(note);
}
```

| Parameter type | Accepts `List<String>` | `add("x")` in the method |
|---|---|---|
| `List` (raw) | Yes | Compiles with an unchecked warning |
| `List<?>` | Yes | Compile error |
| `List<Object>` | No | Compiles |

A type name without arguments is still necessary in a class literal, `List.class`, and it is common in a test such
as `x instanceof List`, where `List<?>` works as well. Everywhere else, `List<?>` is the right type for a list with
an unknown element type.

### Unchecked warnings

An *unchecked* warning means that the compiler can't guarantee the type safety of a line. Typical causes are a call
to a method of a raw type, an assignment from a raw type to a parameterized type (unchecked conversion), and a cast
such as `(List<String>) object` (unchecked cast). By default `javac` prints only a short note that a file "uses
unchecked or unsafe operations"; the option `-Xlint:unchecked` shows every single place.

An unchecked cast is checked only as far as the erased type goes. `(List<String>) object` fails at run time if the
object is not a list, but it succeeds for a list of integers. A cast to a type variable, `(T) object`, is not
checked at all if `T` has no bound.

### Heap pollution

*Heap pollution* means that a variable of a parameterized type refers to an object that doesn't match this type,
for example a `List<String>` that contains an `Integer`. Nothing happens when the wrong element is stored. The
`ClassCastException` comes later, at the line that reads the element as a `String`. In the following example the
list accepts the number, and only the assignment to `first` fails.

```java
List<String> names = new ArrayList<>();
List raw = names;
raw.add(42);
System.out.println(names.size() + " element");
try {
    String first = names.get(0);
} catch (ClassCastException e) {
    System.out.println("failed when reading");
}
```
```output
1 element
failed when reading
```

If it is unclear which code puts the wrong element into a list, `Collections.checkedList(list, String.class)`
helps. The wrapper checks each element at run time when it is added, so the `ClassCastException` is thrown by the
guilty `add` call.

### Suppressing a warning

`@SuppressWarnings("unchecked")` hides the warning and changes nothing else. It is acceptable only if the code is
proven to be safe, and a comment should give the reason. The annotation belongs on the smallest possible part, best
on the declaration of one local variable, because on a whole class it also hides future mistakes. It can't be put
on a plain statement such as `return (T) value;`, so the value is first assigned to an annotated local variable.

## 12. Generic arrays and varargs

### Why generic arrays are forbidden

An array checks the type of each stored element at run time, but erasure removes the information that this check
would need. Therefore Java forbids creating an array of a parameterized type or of a type variable. `new
List<String>[10]` and `new T[10]` both give the compile error "generic array creation". Declaring a variable of the
type `List<String>[]` or `T[]` is allowed; only the creation is not. An array with an unbounded wildcard, `new
List<?>[10]`, may be created.

```java error
List<String>[] groups = new List<String>[10];
```

The simplest alternative is a list instead of an array: `List<List<String>>`. It has no such restriction and gives
full type checks.

### An array inside a generic class

A generic container that needs an array has two options. It can create an `Object[]` and cast it to `E[]` once. Or
it keeps the field as `Object[]` and casts each element when reading, as the `ArrayList` of OpenJDK does. Both need
a suppressed unchecked warning, and both are safe as long as the array never leaves the class.

```java
class SmallStack<E> {
    private final Object[] items = new Object[8];
    private int size;

    void push(E item) { items[size++] = item; }

    E pop() {
        @SuppressWarnings("unchecked") // push stores only elements of type E
        E item = (E) items[--size];
        items[size] = null;
        return item;
    }
}

SmallStack<String> stack = new SmallStack<>();
stack.push("a");
stack.push("b");
System.out.println(stack.pop() + stack.pop());
```
```output
ba
```

If the array does leave the class, the cast shows its weakness. A method `E[] toArray()` that returns an `Object[]`
cast to `E[]` compiles. A caller that writes `String[] all = stack.toArray()` then gets a `ClassCastException`,
because the real object is an `Object[]` and not a `String[]`.

### Creating an array of the right type

`Array.newInstance(type, length)` from `java.lang.reflect` creates an array with a real element type if a `Class`
object is available. Its return type is `Object`, so a cast to `T[]` with an unchecked warning is needed. This cast
is correct, because the array really has the element type.

The method `Collection.toArray` solves the same task with an example array or a function. `list.toArray(new
String[0])` and `list.toArray(String[]::new)` return a `String[]`, while `list.toArray()` without an argument
always returns an `Object[]`.

### Varargs of a generic type

A varargs parameter is an array. A method `static <T> List<T> listOf(T... items)` therefore needs an array of a
generic type, and if it is called with `List<String>` arguments, the compiler creates a `List[]` and warns at the
call: "unchecked generic array creation for varargs parameter". At the declaration, the warning is "Possible heap
pollution from parameterized vararg type".

The annotation `@SafeVarargs` on the method removes both warnings, also for all callers. With it, the author
promises that the method doesn't store anything in the array and doesn't hand the array to other code. The
annotation is allowed only on methods that can't be overridden: `static`, `final` and `private` methods, and
constructors. On another instance method it is a compile error.

```java
@SafeVarargs static <T> List<T> concat(List<? extends T>... parts) {
    List<T> all = new ArrayList<>();
    for (List<? extends T> part : parts) {
        all.addAll(part);
    }
    return all;
}

List<Number> numbers = concat(List.of(1, 2), List.of(0.5));
System.out.println(numbers);
```
```output
[1, 2, 0.5]
```

Returning the varargs array breaks the promise. In the next example `pair` calls `toArray`, and at that place the
type `T` is unknown, so the compiler creates an `Object[]`. The caller expects a `String[]`, and the hidden cast
throws a `ClassCastException`, although the source code contains no cast.

```java throws
<T> T[] toArray(T... items) {
    return items;
}

<T> T[] pair(T a, T b) {
    return toArray(a, b);
}

String[] words = pair("a", "b");
```

## 13. Class objects as type tokens

### Class of T

The class `Class` is generic itself: `String.class` has the type `Class<String>`. A parameter `Class<T> type` gives
a method the type information that erasure removes. Such a parameter is called a *type token*. With it, the method
can test an object with `type.isInstance(object)`, convert it with `type.cast(object)`, and create arrays.

```java
<T> List<T> only(Class<T> type, List<?> values) {
    List<T> result = new ArrayList<>();
    for (Object value : values) {
        if (type.isInstance(value)) {
            result.add(type.cast(value));
        }
    }
    return result;
}

List<Integer> numbers = only(Integer.class, List.of("a", 1, 2.5, 7));
System.out.println(numbers);
```
```output
[1, 7]
```

The difference between `(T) object` and `type.cast(object)` is the time of the check. The first is an unchecked
cast that lets a wrong object pass. `type.cast` checks at once and throws a `ClassCastException` for a wrong type.
For `null`, `cast` returns `null`, while `isInstance(null)` returns `false`.

### Primitive class objects

`int.class` has the type `Class<Integer>`, just like `Integer.class`, but the two are different objects.
`int.class.isInstance(5)` is always `false`, because the argument is boxed to an `Integer`, and `int.class.cast(5)`
throws a `ClassCastException`. A method with a type token should therefore be called with the wrapper class.

### Creating objects with a type token

`type.getDeclaredConstructor().newInstance()` calls the constructor without parameters and returns a `T`. It fails
with a `NoSuchMethodException` if there is no such constructor, for example for `Integer`. All these problems
appear only at run time. A `Supplier<T>` such as `Order::new` is checked by the compiler and is the better choice
when the caller can provide it.

### A container with different types

A map with `Class<?>` keys can hold one value for each type in a type-safe way. The declaration of the map doesn't
express that the value belongs to the class in the key, but the methods `put` and `get` guarantee it. In this
container, `get(Integer.class)` returns an `Integer` without a cast in the calling code.

```java
class Settings {
    private final Map<Class<?>, Object> values = new HashMap<>();

    <T> void put(Class<T> type, T value) { values.put(type, type.cast(value)); }

    <T> T get(Class<T> type) { return type.cast(values.get(type)); }
}

Settings settings = new Settings();
settings.put(String.class, "dark");
settings.put(Integer.class, 12);
int size = settings.get(Integer.class);
System.out.println(settings.get(String.class) + " " + size);
```
```output
dark 12
```

A type token can't describe a parameterized type. There is no `List<String>.class`, so the container can hold only
one value under `List.class`, not one for `List<String>` and another for `List<Integer>`.

## 14. Recursive bounds, API design and typical mistakes

### A type that is comparable with itself

In `<T extends Comparable<T>>` the type parameter appears in its own bound. This *recursive bound* means: `T` is a
type whose objects can be compared with other objects of the same type. A method `max` with this bound works for
`Integer` and `String`, and the compiler rejects a list of `Object`.

A more flexible form is `<T extends Comparable<? super T>>`. It also accepts a class that inherits its `compareTo`
method. In the example, `Apple` is a `Comparable<Fruit>` and not a `Comparable<Apple>`. With the simple bound `T
extends Comparable<T>`, the call with a `List<Apple>` would not compile.

```java
class Fruit implements Comparable<Fruit> {
    int grams;

    public int compareTo(Fruit other) { return Integer.compare(grams, other.grams); }
}

class Apple extends Fruit {
    Apple(int grams) { this.grams = grams; }
}

<T extends Comparable<? super T>> T max(List<T> items) {
    T best = items.get(0);
    for (T item : items) {
        if (item.compareTo(best) > 0) best = item;
    }
    return best;
}

List<Apple> apples = List.of(new Apple(120), new Apple(180));
Apple heaviest = max(apples);
System.out.println(heaviest.grams);
```
```output
180
```

All enums use a recursive bound too. The class `Enum` is declared as `Enum<E extends Enum<E>>`, so `compareTo` of
an enum accepts only constants of the same enum type.

### Builders with inheritance

A base builder whose methods return `this` has a problem: the return type is the base class, and the methods of the
subclass are no longer available in the call chain. The solution is a type parameter for the type of the subclass.
Each subclass passes itself as the type argument, and an abstract method `self()` returns `this` with the right
type and without an unchecked cast.

```java
abstract class Builder<B extends Builder<B>> {
    String name;

    abstract B self();

    B name(String name) { this.name = name; return self(); }
}

class CarBuilder extends Builder<CarBuilder> {
    int doors;

    CarBuilder self() { return this; }

    CarBuilder doors(int doors) { this.doors = doors; return this; }
}

CarBuilder car = new CarBuilder().name("Punto").doors(3);
System.out.println(car.name + " " + car.doors);
```
```output
Punto 3
```

The bound doesn't force a subclass to name itself. `class VanBuilder extends Builder<CarBuilder>` compiles as long
as its `self()` returns a `CarBuilder`, so the pattern relies on the discipline of the author.

### Designing generic methods

- Use wildcards in the parameters of public methods according to PECS, and exact types in the return value.
- Prefer a `List<T>` to an array `T[]` in a signature, since lists and generics work together without warnings.
- Don't declare a type parameter that appears only in the return type. `static <T> T load(String key)` lets the
  caller choose any type, so `Integer n = load("name")` compiles and may fail at run time. A `Class<T>` parameter
  makes it safe.
- Accept a general type such as `Collection<? extends E>` if the method only iterates over the elements.

### Reading compiler messages

| Message of `javac` | Usual reason |
|---|---|
| `List<Integer> cannot be converted to List<Number>` | Invariance; a wildcard is missing |
| `int cannot be converted to CAP#1` | Adding to a list with an `extends` or unbounded wildcard |
| `cannot find symbol ... class T` | The declaration `<T>` before the return type is missing |
| `inference variable T has incompatible bounds` | The arguments or the target don't fit one type `T` |
| `non-static type variable T cannot be referenced` | `T` of the class used in a static member |
| `unchecked cast` (warning) | A cast to a type that can't be checked at run time |

A message such as "CAP#1 extends Number from capture of ? extends Number" is best read from the end: the source
contains the wildcard `? extends Number`, and the compiler gave the unknown type the name `CAP#1`. If a long call
chain gives an unclear message, splitting it into steps with declared variable types shows which call has the wrong
type.

### Methods that accept Object

Some methods of generic collections deliberately take `Object` and not the element type, for example `contains`,
`remove(Object)` and `Map.get`. The compiler doesn't notice a wrong type there. The set below contains `Long`
values, but the search uses an `Integer`. Both calls compile, and the first one returns `false`, because an
`Integer` is never equal to a `Long`.

```java
Set<Long> ids = new HashSet<>(List.of(1L, 2L));
System.out.println(ids.contains(1));
System.out.println(ids.contains(1L));
```
```output
false
true
```

> Common mistake: Passing an `int[]` to a generic varargs method. In `Arrays.asList(new int[] {1, 2})` the type `T`
> can't be `int`, so `T` becomes `int[]`, and the result is a list with one element, the array itself. With an
> `Integer[]` the list has two elements.
