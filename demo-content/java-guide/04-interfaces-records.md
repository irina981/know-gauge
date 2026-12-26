---
title: Interfaces, Enums, Records and Sealed Types
pdf: Java Guide - 04 Interfaces Enums Records.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Interfaces, Enums, Records and Sealed Types

This chapter covers the kinds of types that Java offers besides ordinary classes, and the pattern matching features
that work with them. It ends with a short look at annotations.

**In this chapter:**

- Declaring and implementing interfaces
- Default, static and private interface methods
- Conflicts and the choice between interface and abstract class
- Enum basics
- Enums with state and behaviour
- EnumSet and EnumMap
- Records
- Record constructors and restrictions
- Sealed classes and interfaces
- Patterns with instanceof
- Switch expressions
- Patterns in switch
- Record patterns
- Annotations

## 1. Declaring and implementing interfaces

### What an interface contains

An interface describes what a type can do, without fixing how an object stores its data. A method in an interface
without a body is implicitly `public` and `abstract`, so writing these modifiers is allowed but unnecessary. A
method in an interface can't be `protected`, `final` or package-private. An interface has no constructors, no
instance fields and no initializer blocks, and it can't be instantiated with `new`.

Every field of an interface is implicitly `public`, `static` and `final`. It is a constant and needs an initializer
in its declaration. Assigning a new value to it is a compile-time error, in the interface and in every implementing
class. A class or interface that is nested in an interface is implicitly `public` and `static`. For an interface
`Limits` with the constant `int MAX = 10;`, the statement `Limits.MAX = 20;` does not compile.

### Implementing an interface

A class implements an interface with the keyword `implements` and can implement any number of interfaces. A
concrete class has to implement all abstract methods. An abstract class may leave some of them open. Because these
methods are `public`, the implementation has to be `public` too. Forgetting this modifier is a frequent error: the
class below does not compile, because `price()` without a modifier would have weaker access than the interface
method.

```java error
interface Priced {
    int price();
}
class Book implements Priced {
    int price() { return 12; }
}
```

The keyword depends on the kinds of the two types. A class `extends` a class, a class `implements` an interface,
and an interface `extends` other interfaces. An interface can extend several interfaces at once, for example
`interface Report extends Printable, Sendable`. An interface can never implement an interface or extend a class. In
a class declaration, `extends` comes before `implements`.

### Interfaces as types

An interface is a reference type. A variable of an interface type can refer to an object of any class that
implements the interface. Only the methods of the interface and of `Object` can be called through it. Code that
uses the interface type for its parameters works with classes that are written later.

```java
interface Playable { String play(); }
class Song implements Playable {
    public String play() { return "la la"; }
}
class Film implements Playable {
    public String play() { return "action"; }
}

for (Playable p : List.of(new Song(), new Film()))
    System.out.println(p.play() + " " + (p instanceof Film));
```
```output
la la false
action true
```

A marker interface has no methods at all. It only says something about the class, and other code tests it with
`instanceof`. `java.io.Serializable`, `Cloneable` and `java.util.RandomAccess` are marker interfaces. A functional
interface has exactly one abstract method and can be implemented with a lambda expression. Default methods, static
methods and abstract methods that repeat a `public` method of `Object` don't count, so `Comparator` is a functional
interface although it also declares `equals`.

## 2. Default, static and private interface methods

### Default methods

A default method is an instance method with a body in an interface. It is declared with the keyword `default` and
is implicitly `public`. Implementing classes inherit it and may override it. Default methods came with Java 8, so
that new methods could be added to existing interfaces without breaking the classes that implement them.
`List.sort` and `Map.getOrDefault` are default methods.

```java
interface Named {
    String name();
    default String greeting() { return "Hello, " + name(); }
}
class Guest implements Named {
    public String name() { return "Mia"; }
}
class Robot implements Named {
    public String name() { return "R2"; }
    @Override public String greeting() { return "Beep " + name(); }
}

System.out.println(new Guest().greeting());
System.out.println(new Robot().greeting());
```
```output
Hello, Mia
Beep R2
```

In the example, `Guest` inherits `greeting` and supplies only `name`. A default method has no access to instance
fields, because an interface has none. It can only work with its parameters, with constants and with other methods
of the interface, called on `this`.

A default method can't override a method of `Object`. An interface with `default String toString()`, `default
boolean equals(Object o)` or `default int hashCode()` does not compile. The reason is that every class already
inherits these methods from `Object`, and a method inherited from a class always wins over a default method. The
default version could never be used.

### Static methods in interfaces

An interface can contain static methods with a body. They are `public` unless they are declared `private`. A static
interface method is called only with the name of its interface, such as `Comparator.naturalOrder()` or `List.of(1,
2)`. It is not inherited: neither the name of an implementing class nor an object can be used to call it. This
differs from static methods of classes, which subclasses inherit.

```java error
interface Shape {
    static Shape unit() { return new Square(); }
}
class Square implements Shape { }

Shape s = Square.unit();
```

The last line does not compile, because `unit` belongs only to `Shape`. The call `Shape.unit()` is correct. Even a
call through a variable of the interface type, such as `s.unit()`, is rejected by the compiler.

### Private methods in interfaces

Since Java 9, an interface can have `private` methods with a body. They hold code that several default methods
share, and they are not visible to implementing classes. A private method may be an instance method or `static`. A
default method can call both kinds, while a static method of the interface can call only the static ones without an
object. `private` and `default` can't be combined.

```java
interface Log {
    void write(String line);
    default void info(String text) { write(line("INFO", text)); }
    default void error(String text) { write(line("ERROR", text)); }
    private static String line(String level, String text) {
        return level + ": " + text;
    }
}

Log log = System.out::println;
log.info("started");
log.error("disk full");
```
```output
INFO: started
ERROR: disk full
```

| Method in an interface | Body | Implicit modifiers | Inherited by classes | Since |
|---|---|---|---|---|
| abstract | no | `public abstract` | yes, has to be implemented | Java 1.0 |
| `default` | yes | `public` | yes, can be overridden | Java 8 |
| `static` | yes | `public` | no | Java 8 |
| `private`, also `private static` | yes | none | no | Java 9 |

## 3. Conflicts and the choice between interface and abstract class

### Three rules for inherited methods

A class can inherit methods with the same signature from several places. Java decides with three rules.

1. A method from a class wins over a default method from an interface.
2. Otherwise the default method of the most specific interface wins, so a subinterface beats its superinterface.
3. If neither rule gives one winner, the class has to override the method itself, or it does not compile.

The next example shows that the class wins. `Printer` inherits `status` from the class `Device` and from the
interface `Online`. The method of the class is used, although the interface is named directly in the declaration of
`Printer`.

```java
class Device {
    public String status() { return "class"; }
}
interface Online {
    default String status() { return "interface"; }
}
class Printer extends Device implements Online { }

System.out.println(new Printer().status());
```
```output
class
```

The rule "the class wins" also holds if the method of the superclass is abstract. The default method of the
interface is then not used as the implementation, and a concrete subclass has to implement the method itself.

### Resolving a conflict with Interface.super

If two unrelated interfaces have a default method with the same signature, a class that implements both does not
compile until it overrides the method. Inside the overriding method, `Fax.super.send()` calls the default method of
the interface `Fax`. This syntax works only for interfaces that the class names directly in its `implements`
clause.

```java
interface Fax { default String send() { return "fax"; } }
interface Mail { default String send() { return "mail"; } }
class Office implements Fax, Mail {
    @Override
    public String send() { return Fax.super.send() + "+" + Mail.super.send(); }
}

System.out.println(new Office().send());
```
```output
fax+mail
```

A conflict also exists if only one of two unrelated interfaces has a default method and the other one declares the
same method as abstract. The default method isn't used automatically as the implementation, and the class has to
override the method. If both interfaces declare the method as abstract, there is no conflict: one implementation
serves both. If the return types of the two methods are incompatible, such as `int` and `String`, no class can
implement both interfaces.

Two interfaces may contain constants with the same name. A class that implements both compiles, as long as it
doesn't use the simple name. An access such as `SIZE` is ambiguous and a compile-time error, while `Small.SIZE`
works.

### Interface or abstract class

An interface with default methods looks similar to an abstract class. The important difference is state: only a
class can have instance fields and constructors. The second difference is the number: a class extends one class,
but implements many interfaces.

| Question | Interface | Abstract class |
|---|---|---|
| Instance fields | no, only constants | yes |
| Constructors | no | yes |
| How many per class | any number | one |
| Access of methods | `public` or `private` | all four levels |
| `final` methods | no | yes |
| Can be used by a record or an enum | yes | no |
| Can be implemented by a lambda | yes, if functional | no |

An interface is usually the better choice for a type that callers see, because classes with different superclasses
can implement it. An abstract class fits when related classes share fields and code. Both can be combined, as the
JDK does with `List` and `AbstractList`: the interface is the type, and the abstract class offers a partial
implementation.

> Common mistake: adding a new abstract method to a published interface. Every existing implementing class stops
> compiling until it has the method. A default method avoids this, if a sensible general implementation exists.

## 4. Enum basics

### A fixed set of constants

An enum is a class with a fixed set of named instances. The declaration `enum Size { SMALL, MEDIUM, LARGE }`
creates exactly three objects when the class is initialized. No other objects can be created: `new Size()` does not
compile, and creating one by reflection fails with an exception. A parameter of type `Size` can therefore hold only
one of the three constants or `null`, while an `int` or `String` parameter would accept any value.

Because each constant exists only once, enum constants can be compared with `==`. The result is the same as with
`equals`, which is `final` in `Enum`. The operator has two advantages: it throws no `NullPointerException`, and the
compiler reports a comparison of two different enum types.

### Methods that every enum has

The compiler gives each enum the static methods `values()` and `valueOf(String)`. All enums extend `java.lang.Enum`
and inherit `name()`, `ordinal()`, `compareTo` and `toString`. `ordinal()` is the position in the declaration,
starting at 0. `compareTo` compares the positions, so the natural order of an enum is the order of declaration and
not the alphabet.

```java
enum Size { SMALL, MEDIUM, LARGE }

System.out.println(Arrays.toString(Size.values()));
System.out.println(Size.MEDIUM.ordinal());
System.out.println(Size.LARGE.compareTo(Size.SMALL) > 0);
System.out.println(Size.valueOf("SMALL") == Size.SMALL);
```
```output
[SMALL, MEDIUM, LARGE]
1
true
true
```

`values()` returns a new array on every call. Changing this array doesn't change the enum, but calling `values()`
in a hot loop creates many arrays. `valueOf` needs the exact name of a constant. `Size.valueOf("small")` throws an
`IllegalArgumentException`, because upper and lower case are different, and `Size.valueOf(null)` throws a
`NullPointerException`. `valueOf` never returns `null`.

`name()` returns the name from the declaration and is `final`. `toString()` returns the same text by default, but
it can be overridden to give a friendlier text. `valueOf` always works with the declared name and ignores an
overridden `toString`. For storing a constant as text, `name()` is therefore the right method.

> Common mistake: storing `ordinal()` in a database or file. If somebody inserts a new constant in the middle or
> changes the order, all stored numbers get a different meaning. Storing the name survives a new order, and a
> separate field with an explicit code survives renaming too.

### Enums in a classic switch

In a `switch` over an enum, the case labels usually are the simple names of the constants: `case SMALL`. Since Java
21, the qualified form `case Size.SMALL` is allowed too. In older versions, it was an error. A classic `switch`
throws a `NullPointerException` when the value is `null`, and a `default` branch doesn't change that.

## 5. Enums with state and behaviour

### Fields and constructors

An enum can have fields, constructors and methods. The arguments for the constructor are written after the name of
the constant. The list of constants has to come first in the enum and ends with a semicolon if anything follows. An
enum constructor is always `private`: it may be written without a modifier, while `public` and `protected` don't
compile.

```java
enum Planet {
    EARTH(5.97e24, 6.371e6), MARS(6.42e23, 3.390e6);

    private final double mass;
    private final double radius;
    Planet(double mass, double radius) { this.mass = mass; this.radius = radius; }
    double gravity() { return 6.674e-11 * mass / (radius * radius); }
}

System.out.printf(Locale.ROOT, "%.2f %.2f%n",
        Planet.EARTH.gravity(), Planet.MARS.gravity());
```
```output
9.82 3.73
```

The fields of an enum should be `final`, because each constant is shared by the whole program. Java doesn't enforce
this. A changeable field in an enum constant is global state with all its problems.

The constants are created before all other static fields of the enum, in the order of declaration. For this reason
an enum constructor can't access a static field of its own enum, unless the field is a compile-time constant. A map
from code to constant is filled in a `static` block, which runs after all constants exist.

```java
enum Currency {
    EURO("EUR"), DOLLAR("USD");

    private static final Map<String, Currency> BY_CODE = new HashMap<>();
    static {
        for (Currency c : values()) BY_CODE.put(c.code, c);
    }
    private final String code;
    Currency(String code) { this.code = code; }
    static Currency ofCode(String code) { return BY_CODE.get(code); }
}

System.out.println(Currency.ofCode("USD") + " " + Currency.ofCode("XYZ"));
```
```output
DOLLAR null
```

The method `ofCode` returns `null` for an unknown code, because `Map.get` does so. Calling `BY_CODE.put` in the
constructor instead of the static block would be a compile-time error.

### Methods per constant

A constant can have its own class body that overrides methods. If the enum declares an `abstract` method, every
constant has to implement it. This keeps the behaviour next to the constant, and a new constant can't be added
without it. The compiler would report the missing implementation, while a forgotten `case` in a classic `switch`
statement goes unnoticed.

```java
enum Operation {
    ADD { int apply(int a, int b) { return a + b; } },
    MULTIPLY { int apply(int a, int b) { return a * b; } };

    abstract int apply(int a, int b);
}

for (Operation op : Operation.values())
    System.out.println(op + " " + op.apply(3, 4));
System.out.println(Operation.ADD.getClass() == Operation.class);
System.out.println(Operation.ADD.getDeclaringClass() == Operation.class);
```
```output
ADD 7
MULTIPLY 12
false
true
```

A constant with a body is an instance of an anonymous subclass of the enum. `getClass()` then returns this subclass
and not `Operation`. `getDeclaringClass()` returns the enum type for every constant, with or without a body.

### What an enum can't do

An enum can implement interfaces, but it can't extend a class, because it already extends `java.lang.Enum`. No
class can extend an enum either. An enum without constant bodies is implicitly `final`. A nested enum is implicitly
`static`, and since Java 16 an enum can also be declared locally inside a method. The methods `name`, `ordinal`,
`equals`, `hashCode` and `compareTo` are `final` in `Enum`, so an enum can't define another natural order.

### An enum as a singleton

An enum with one constant is a compact and safe way to write a singleton, a class with exactly one instance. The
JVM creates the constant once and thread-safely, when the enum is initialized. Reflection can't create a second
instance, and serialization returns the same object. A singleton written as a class with a private constructor
needs additional code for these cases.

```java
enum Registry {
    INSTANCE;
    private final List<String> names = new ArrayList<>();
    void add(String name) { names.add(name); }
    int size() { return names.size(); }
}

Registry.INSTANCE.add("first");
Registry.INSTANCE.add("second");
System.out.println(Registry.INSTANCE.size());
```
```output
2
```

The enum gives only a safe creation. The list inside `Registry` is still an ordinary `ArrayList`, so changes from
several threads need their own protection.

## 6. EnumSet and EnumMap

### EnumSet

`EnumSet` is a `Set` for the constants of one enum type. It stores the elements as bits, one bit per constant, and
is smaller and faster than a `HashSet`. `EnumSet` is abstract and has no public constructor. Objects are created by
static methods: `of`, `noneOf` (empty), `allOf` (all constants), `range` and `complementOf` (all constants that are
missing in another set).

```java
enum Day { MON, TUE, WED, THU, FRI, SAT, SUN }

Set<Day> free = EnumSet.of(Day.SUN, Day.SAT);
System.out.println(free);
System.out.println(EnumSet.complementOf(EnumSet.copyOf(free)));
System.out.println(EnumSet.range(Day.TUE, Day.THU));
```
```output
[SAT, SUN]
[MON, TUE, WED, THU, FRI]
[TUE, WED, THU]
```

An `EnumSet` always iterates in the order of declaration, whatever the order of insertion. This is why `free`
prints `SAT` first. `EnumSet.range` includes both ends and throws an `IllegalArgumentException` if the first
constant comes after the second one. Adding `null` throws a `NullPointerException`, while `contains(null)` returns
`false`. An `EnumSet` can be changed and is not thread-safe.

`EnumSet` replaces the old style of `int` constants that are combined with bit operators. The expression `flags &
READ` becomes `rights.contains(Right.READ)`. The compiler checks the types, and printing the set shows names
instead of a number.

### EnumMap

`EnumMap` is a `Map` whose keys are the constants of one enum. It stores the values in an array indexed by the
ordinal, so no hash codes are needed. The constructor needs the class of the key type: `new EnumMap<>(Day.class)`.
The entries are iterated in the order of declaration. A `null` key is rejected by `put` with a
`NullPointerException`, but `null` values are allowed.

```java
enum Level { LOW, MIDDLE, HIGH }

Map<Level, Integer> counts = new EnumMap<>(Level.class);
counts.put(Level.HIGH, 3);
counts.put(Level.LOW, 8);
System.out.println(counts);
System.out.println(counts.get(Level.MIDDLE));
```
```output
{LOW=8, HIGH=3}
null
```

A new `EnumMap` is empty: it doesn't contain an entry for every constant. In the example, `get(Level.MIDDLE)`
returns `null`, because no value was stored. An `EnumMap` is better than an array indexed with `ordinal()`, because
it can't be used with a wrong index and accepts only the right key type.

## 7. Records

### What the compiler creates

A record is a class for a fixed group of values. Records are a final feature since Java 16. The declaration `record
Point(int x, int y) { }` is complete. The values in the parentheses are called components. For each component the
compiler creates a `private final` field and a `public` accessor method with the name of the component. It also
creates a constructor with all components, and the methods `equals`, `hashCode` and `toString`.

```java
record Point(int x, int y) { }

Point p = new Point(3, 4);
System.out.println(p.x() + p.y());
System.out.println(p);
System.out.println(p.equals(new Point(3, 4)));
System.out.println(p == new Point(3, 4));
```
```output
7
Point[x=3, y=4]
true
false
```

The accessor of a record is called `x()` and not `getX()`. A record has no setters, because its fields are `final`.
`toString` returns the simple name of the record, followed by the components in square brackets. Two records are
equal if they have the same record class and all their components are equal. The operator `==` still compares
references.

### Adding members to a record

A record can have instance methods, static methods, static fields, nested types and additional constructors. It can
implement interfaces and be generic, such as `record Pair<A, B>(A first, B second) { }`. An accessor can be written
by hand: it has to be `public`, have the same return type as the component, and have no `throws` clause.

```java
record Range(int from, int to) implements Comparable<Range> {
    static final Range EMPTY = new Range(0, 0);
    int length() { return to - from; }
    public int compareTo(Range other) {
        return Integer.compare(length(), other.length());
    }
}

System.out.println(new Range(2, 9).length());
System.out.println(new Range(2, 9).compareTo(Range.EMPTY));
```
```output
7
1
```

### Equality of components

The generated `equals` of a record compares components of a reference type with their `equals` method and handles
`null`. Primitive components are compared with the `compare` method of their wrapper class. For a `double`
component, `NaN` is therefore equal to `NaN`, and `0.0` is not equal to `-0.0`, which is different from the
operator `==`.

An array component is compared by reference, because arrays don't override `equals`. Two records with two equal but
separate arrays are not equal, and `toString` shows the array only as a type and hash code. A `List` is the better
component type, because lists compare their elements.

```java
record Codes(int[] values) { }
record Names(List<String> values) { }

System.out.println(new Codes(new int[] {1}).equals(new Codes(new int[] {1})));
System.out.println(new Names(List.of("a")).equals(new Names(List.of("a"))));
```
```output
false
true
```

### Shallow immutability

A record is only shallowly immutable. Its fields can't be assigned again, but an object in a component can still
change. A record with a `List` component keeps the list it received, so a change of this list from outside is
visible in the record. It also changes the hash code of the record, which is a problem if the record is a key in a
map.

```java
record Team(String name, List<String> members) { }

List<String> list = new ArrayList<>(List.of("Ana"));
Team team = new Team("red", list);
list.add("Ben");
team.members().add("Cem");
System.out.println(team);
```
```output
Team[name=red, members=[Ana, Ben, Cem]]
```

## 8. Record constructors and restrictions

### Canonical and compact constructors

The canonical constructor of a record has exactly the components as parameters. The compiler creates it, unless the
record declares it. There are two ways to declare it. The normal form repeats the parameter list and has to assign
every field. The compact form has no parameter list at all. It is used to check or change the values.

In a compact constructor, the parameters can be assigned new values. After the body has run, the compiler assigns
the parameters to the fields. The body itself can't assign the fields: `this.low = low;` does not compile there. In
the next example, the constructor rejects a wrong order and copies the list, so the record is protected against
later changes.

```java
record Survey(int low, int high, List<String> tags) {
    Survey {
        if (low > high)
            throw new IllegalArgumentException(low + " > " + high);
        tags = List.copyOf(tags);
    }
}

try {
    new Survey(9, 1, List.of());
} catch (IllegalArgumentException e) {
    System.out.println(e.getMessage());
}
```
```output
9 > 1
```

A compact constructor can't contain a `return` statement. Neither form of the canonical constructor may have a
`throws` clause, so it can't throw checked exceptions to its caller. It also can't have less access than the record
itself: a `public` record needs a `public` canonical constructor.

> Common mistake: writing `Survey() { ... }` for a compact constructor. The empty parentheses make it an additional
> constructor without parameters, which does not compile without a call of `this(...)`. The compact form is written
> without parentheses: `Survey { ... }`.

### Additional constructors

A record can have other constructors with different parameters. Each of them has to start with `this(...)`, so that
every object is finally created by the canonical constructor and its checks. A static factory method is an
alternative with a meaningful name. The next example does not compile, because the second constructor assigns the
field itself.

```java error
record Circle(double radius) {
    Circle(int diameter, String unit) {
        this.radius = diameter / 2.0;
    }
}
```

### What a record can't do

A record is implicitly `final` and extends `java.lang.Record`. It can't extend another class, and no class can
extend it. A record can't declare additional instance fields or instance initializer blocks: its state consists
only of the components. An additional value has to be a component, a `static` field, or be calculated in a method.

```java error
record Person(String name) {
    private int age;
}
```

A nested record is implicitly `static`, so it can't use instance members of the enclosing object. A record can also
be declared inside a method. Such a local record can't use the local variables of the method, while a local class
can use effectively final ones. Local records are practical for an intermediate result that only one method needs.

### Changing a value

Java 21 has no built-in way to copy a record with one changed component. The usual solution is a method that calls
the constructor with the new value, for example `Point withX(int newX) { return new Point(newX, y); }`. The
original record stays unchanged. In such a method, the simple name `y` reads the private field directly.

### Record or class

A record fits for data whose parts are all visible: coordinates, results with several values, compound map keys,
data transfer objects. A normal class fits better when the internal data should stay hidden, when the state
changes, or when a superclass is needed. JPA entities can't be records, because JPA requires a class that is not
final and has a constructor without arguments.

| Property | Record | Enum | Ordinary class |
|---|---|---|---|
| Direct superclass | `java.lang.Record` | `java.lang.Enum` | free to choose |
| Number of instances | any | fixed | any |
| Implements interfaces | yes | yes | yes |
| Additional instance fields | no | yes | yes |
| Generated `equals` by content | yes | no, identity | no, identity |
| Can be generic | yes | no | yes |

## 9. Sealed classes and interfaces

### Limiting the subtypes

A sealed class or interface names the types that may extend or implement it directly. Sealed types are a final
feature since Java 17. The declaration `sealed interface Shape permits Circle, Square` allows exactly these two
direct subtypes. Another class that implements `Shape` does not compile. In contrast, a `final` class allows no
subtype, and an ordinary class allows any number.

```java error
sealed interface Shape permits Circle, Square { }
record Circle(double radius) implements Shape { }
record Square(double side) implements Shape { }
record Triangle(double base, double height) implements Shape { }
```

The record `Triangle` causes the error, because it is missing in the `permits` list. The list can be left out if
all direct subtypes are in the same source file. The compiler then finds them itself. Without a `permits` list and
without any subtype in the file, a sealed type does not compile.

### The three modifiers for subtypes

Every permitted class has to say how the hierarchy continues. It has to use exactly one of three modifiers.

| Modifier | Meaning for further subclasses |
|---|---|
| `final` | no subclasses |
| `sealed` | only the subclasses that it permits itself |
| `non-sealed` | any subclass, the hierarchy is open again |

A record, and an enum without constant bodies, is implicitly `final` and needs no modifier. An interface can't be
`final`, so a permitted interface has to be `sealed` or `non-sealed`. A permitted class without any of the three
modifiers is a compile-time error, as in this example.

```java error
sealed abstract class Account permits Savings { }
class Savings extends Account { }
```

A `non-sealed` class opens only its own branch. If the sealed interface `Vehicle` permits `Car` and `Special`, and
`Special` is `non-sealed`, any class may extend `Special`, but still no other class may extend `Vehicle` directly.
Every object of type `Vehicle` is still a `Car` or a `Special`.

### Where the subtypes have to be

A permitted subtype has to extend or implement the sealed type directly. A class that is named in `permits` but
doesn't do that is an error. In a named module, all permitted subtypes have to be in the same module as the sealed
type. In the unnamed module, which is used by programs without `module-info.java`, they have to be in the same
package.

Local classes, anonymous classes and lambda expressions can't be direct subtypes of a sealed type. A sealed
interface with one method therefore can't be used as a functional interface. By reflection, `Class.isSealed()`
tells whether a type is sealed, and `getPermittedSubclasses()` returns the permitted types.

### What sealed types are used for

A sealed hierarchy describes a closed set of alternatives, for example a payment by card, by cash or by transfer.
An enum describes a closed set of single objects, while a sealed interface describes a closed set of types, each
with its own data and any number of objects. The compiler knows all alternatives and can check that a `switch`
handles each of them. Together with records, this style is often called algebraic data types.

Sealed is different from access control. A `public` sealed interface can be used by everybody as the type of
variables and parameters. Only creating new direct subtypes is restricted. Before Java 17, a package-private
constructor of an abstract class had a similar effect, but the compiler couldn't use it for checking a `switch`.

## 10. Patterns with instanceof

### Test and cast in one step

Since Java 16, `instanceof` can declare a variable for the tested object. The expression `o instanceof String s` is
a type pattern. If `o` is a `String`, the result is `true` and `s` refers to the same object with the type
`String`. No cast is needed. If `o` is `null`, the result is `false`, exactly as with the classic form of
`instanceof`.

```java
String describe(Object o) {
    if (o instanceof String s && s.length() > 3)
        return "long text " + s.toUpperCase();
    if (o instanceof Integer i)
        return "number " + (i + 1);
    return "other";
}

System.out.println(describe("java"));
System.out.println(describe("abc"));
System.out.println(describe(41));
System.out.println(describe(null));
```
```output
long text JAVA
other
number 42
other
```

### The scope of a pattern variable

A pattern variable exists only where the compiler can be sure that the pattern has matched. In `o instanceof String
s && s.isEmpty()`, the right side is evaluated only after a match, so `s` can be used. With `||`, the right side is
evaluated when the pattern has not matched, so the following method does not compile.

```java error
boolean test(Object o) {
    return o instanceof String s || s.isEmpty();
}
```

The scope can also reach beyond the `if` statement. If the condition is negated and the `if` block always leaves
the method, for example with `return` or `throw`, the variable is available in the rest of the method. This allows
a check at the top without deeper nesting.

```java
int length(Object o) {
    if (!(o instanceof String s)) {
        return -1;
    }
    return s.length();
}

System.out.println(length("four") + " " + length(4));
```
```output
4 -1
```

In the method `length`, the variable `s` can't be used inside the `if` block, because there the pattern has not
matched. After the block it is in scope. If the block didn't end with `return`, the last line would not compile.

### Rules for pattern variables

A pattern variable is not implicitly `final` and can be assigned, although this is rarely useful. It can't have the
name of a local variable that is already in scope. It may have the name of a field, which it then shadows. The
variable of one `if` branch isn't visible in the next one, so several branches can use the same name with different
types.

The compiler rejects a pattern that can never match. If `text` is a `String`, `text instanceof Integer i` does not
compile. In Java 21, a pattern whose type is the declared type or a supertype is allowed: `text instanceof String
s` compiles and is a null check with a new variable. Java 16 to 20 reported an error for it. A pattern with a
primitive type, such as `o instanceof int i`, is not possible in Java 21.

## 11. Switch expressions

### Arrow labels and values

Since Java 14, `switch` can be an expression that has a value. With the arrow form `case A -> value`, only the code
right of the arrow runs. There is no fall-through and no `break`. One label can have several constants, separated
by commas. The whole expression can be assigned, returned or passed as an argument.

```java
enum Month { JAN, FEB, MAR, APR }

int days(Month month) {
    return switch (month) {
        case JAN, MAR -> 31;
        case APR -> 30;
        case FEB -> 28;
    };
}

System.out.println(days(Month.FEB) + " " + days(Month.MAR));
```
```output
28 31
```

If a `switch` expression is the last part of a statement, the statement needs its semicolon after the closing
brace: `int n = switch (x) { ... };`. The right side of an arrow can be an expression, a block or a `throw`
statement. Arrow labels can also be used in a `switch` statement, which has no value but gets the same behaviour
without fall-through.

### yield

If a branch of a `switch` expression needs several statements, they are written in a block, and `yield` gives the
value of the branch. `yield` ends the `switch` expression, not the method. A `return` inside of a `switch`
expression does not compile. A block in a switch expression that can end without `yield` or an exception is a
compile-time error.

```java
int cost(String size) {
    return switch (size) {
        case "S" -> 5;
        case "L" -> {
            int base = 5;
            yield base * 2;
        }
        default -> throw new IllegalArgumentException("size " + size);
    };
}

System.out.println(cost("S") + cost("L"));
```
```output
15
```

The old form with a colon can be used in an expression too. Then every value needs `yield`, and fall-through is
possible as in the classic statement. Arrow labels and colon labels can't be mixed in one `switch`. `yield` is not
a full keyword: a variable may still be called `yield`, but a class can't.

### Exhaustiveness

A `switch` expression has to be exhaustive: there has to be a branch for every possible value. For an enum, naming
all constants is enough. For `int` or `String`, a `default` branch is necessary. The next example does not compile,
because the constant `YELLOW` has no branch.

```java error
enum Light { RED, YELLOW, GREEN }

Light light = Light.RED;
String action = switch (light) {
    case RED -> "stop";
    case GREEN -> "go";
};
```

For an enum, leaving out `default` has an advantage. When a new constant is added later, the compiler reports every
`switch` expression that doesn't handle it. With a `default` branch, the new constant silently takes this branch.
If the enum was changed and the code with the `switch` wasn't compiled again, an unknown constant leads to a
`MatchException` at run time in Java 21.

A `switch` statement over an enum, a number or a string with only constant labels doesn't have to be exhaustive. A
value without a branch is ignored. This is the rule of the classic statement, and it also holds with arrow labels.

| Property | `switch` statement | `switch` expression |
|---|---|---|
| Has a value | no | yes |
| Has to be exhaustive | only with patterns or `case null` | always |
| Leaves the switch with | `break`, also `return` | `yield` or the value after the arrow |
| Fall-through | only with colon labels | only with colon labels |

## 12. Patterns in switch

### Type patterns as case labels

Since Java 21, case labels can be type patterns, and the value in the parentheses of `switch` can have any
reference type. The first matching label from top to bottom is chosen. The pattern variable is available in its
branch. Before Java 21, only `int`, `short`, `char`, `byte`, their wrappers, `String` and enums were allowed. The
primitive types `long`, `float`, `double` and `boolean` are still not possible in Java 21.

```java
String format(Object o) {
    return switch (o) {
        case Integer i when i < 0 -> "negative";
        case Integer i -> "int " + i;
        case String s -> "text " + s.length();
        case int[] array -> "array of " + array.length;
        default -> "unknown";
    };
}

System.out.println(format(-5) + ", " + format(7));
System.out.println(format("abc") + ", " + format(new int[2]) + ", " + format(2.5));
```
```output
negative, int 7
text 3, array of 2, unknown
```

### Guards with when

A guard is a condition after a pattern, introduced by `when`. The branch is chosen only if the pattern matches and
the condition is `true`. Otherwise the search continues with the next label. In the method `format`, the value 7
matches the type `Integer`, but not the guard `i < 0`, so the second label handles it. A guard is allowed only
after a pattern, not after a constant such as `case "A"`.

`when` is a contextual keyword, so existing variables with this name still compile. A guard can use the pattern
variable and other variables that are effectively final. It should not have side effects, because it isn't obvious
how many guards run before a branch is found.

### Dominance

A label dominates a later one if it matches everything that the later one matches. The later label could never be
reached, and the compiler reports an error. The order of patterns therefore goes from specific to general. In the
next example, every `String` is a `CharSequence`, so the second label is dominated and the code does not compile.

```java error
Object value = "text";
String result = switch (value) {
    case CharSequence cs -> "sequence";
    case String s -> "string";
    default -> "other";
};
```

A label with a guard doesn't dominate a label with the same pattern without a guard, because the guard can be
`false`. The opposite order is an error: `case Integer i` before `case Integer i when i > 0`. A type pattern also
dominates constants of its type, so `case Integer i` can't stand before `case 1`. For readers, `default` belongs at
the end. Before a type pattern or a `case null`, a `default` label is a compile-time error.

### Exhaustiveness with sealed types

A `switch` with patterns has to be exhaustive, as an expression and as a statement. For the type `Object`, this
needs a `default` branch or a pattern for `Object`. For a sealed interface or a sealed abstract class, it is enough
to handle all permitted subtypes. Labels with a guard don't count, because their condition can be `false`.

```java
sealed interface Payment permits Cash, Card { }
record Cash(int amount) implements Payment { }
record Card(int amount, String number) implements Payment { }

int fee(Payment payment) {
    return switch (payment) {
        case Cash cash -> 0;
        case Card card -> card.amount() / 100;
    };
}

System.out.println(fee(new Cash(900)) + " " + fee(new Card(900, "42")));
```
```output
0 9
```

The method `fee` needs no `default`. If a third permitted type is added to `Payment`, `fee` stops compiling until
it handles the new type. This is the main reason to combine sealed types with `switch`. A `default` branch would
hide the missing case.

A `switch` can't contain both a `default` label and a pattern that matches every value, such as `case Object o` for
a value of type `Object`. The compiler reports the duplicate, because both cover all remaining values.

### null in switch

A `switch` throws a `NullPointerException` for `null`, unless it has a label `case null`. This is true for
constants and for patterns: neither `default` nor `case Object o` catches `null` on its own. `case null` can be
combined only with `default`, written as `case null, default ->`. In the example, the first call reaches the branch
for `null`.

```java
String check(String text) {
    return switch (text) {
        case null -> "missing";
        case "" -> "empty";
        case String s when s.isBlank() -> "blank";
        case String s -> s.strip();
    };
}

System.out.println(check(null) + ", " + check("  ") + ", " + check(" ok "));
```
```output
missing, blank, ok
```

The `switch` in `check` mixes a constant, a guard and an unconditional pattern. It is exhaustive without `default`,
because `case String s` matches every `String` that is not `null`. A `switch` statement with a `case null` label
has to be exhaustive, even if all its other labels are constants.

## 13. Record patterns

### Taking a record apart

A record pattern tests whether an object is a certain record and reads its components at the same time. Record
patterns are a final feature since Java 21. The pattern `Point(int x, int y)` matches a `Point` and declares the
variables `x` and `y`. The number of patterns in the parentheses has to be the number of components. The names can
be chosen freely and don't have to be the names of the components.

```java
record Point(int x, int y) { }

Object o = new Point(3, 4);
if (o instanceof Point(int a, int b)) {
    System.out.println(a * b);
}
if (o instanceof Point(var a, var b) && a > b) {
    System.out.println("wide");
}
```
```output
12
```

The second `if` in the example prints nothing, because 3 is not greater than 4. With `var`, the compiler takes the
type of the component. For a primitive component, the pattern has to have exactly the same type in Java 21:
`Point(long a, long b)` does not compile for `int` components. Record patterns read the values through the accessor
methods of the record. If an accessor throws an exception, the match ends with a `MatchException` that has this
exception as its cause.

### Nested patterns

The components of a record pattern can be record patterns themselves. The whole pattern matches only if all inner
patterns match. This replaces a chain of casts, null checks and accessor calls. In the example, `Line` contains two
points, and the pattern reads two values from the depth of the structure.

```java
record Point(int x, int y) { }
record Line(Point start, Point end) { }

int width(Object o) {
    return switch (o) {
        case Line(Point(var x1, var y1), Point(var x2, var y2)) -> Math.abs(x2 - x1);
        default -> -1;
    };
}

System.out.println(width(new Line(new Point(1, 1), new Point(6, 2))));
System.out.println(width(new Line(null, new Point(6, 2))));
```
```output
5
-1
```

The second line of output is `-1`, because a record pattern never matches `null`. The inner pattern `Point(var x1,
var y1)` fails for the missing start point, and no `NullPointerException` is thrown. All variables of a pattern
have to be named in Java 21. The underscore for unused variables is a preview feature in Java 21 and final since
Java 22.

### null inside of a record

A type pattern inside a record pattern can match `null` if it covers every value of the component. For `record
Box(String text)`, the pattern `Box(String s)` matches `new Box(null)`, and `s` is `null`. For `record
Holder(Object content)`, the pattern `Holder(String s)` doesn't match `new Holder(null)`, because `String` covers
only a part of the type `Object`. The pattern `Holder(var c)` matches it.

```java
record Box(String text) { }
record Holder(Object content) { }

System.out.println(new Box(null) instanceof Box(String s));
Object holder = new Holder(null);
System.out.println(holder instanceof Holder(String s));
System.out.println(holder instanceof Holder(var c));
```
```output
true
false
true
```

### Record patterns and exhaustiveness

The compiler also checks combinations of nested patterns. If `Shape` is sealed with the records `Circle` and
`Square`, a `switch` over a `Circle(double r)` and a `Square(double side)` is exhaustive. A record pattern counts
as covering its record only if its inner patterns cover all component values. `Holder(String s)` alone is not
exhaustive for `Holder`, because its `content` can be any object.

```java
sealed interface Expr permits Num, Add, Mul { }
record Num(int value) implements Expr { }
record Add(Expr left, Expr right) implements Expr { }
record Mul(Expr left, Expr right) implements Expr { }

int eval(Expr e) {
    return switch (e) {
        case Num(int value) -> value;
        case Add(Expr l, Expr r) -> eval(l) + eval(r);
        case Mul(Expr l, Expr r) -> eval(l) * eval(r);
    };
}

System.out.println(eval(new Add(new Num(2), new Mul(new Num(3), new Num(4)))));
```
```output
14
```

The method `eval` calculates `2 + 3 * 4` from a tree of records. An alternative is an abstract method `eval()` in
the interface, implemented by each record. With the method, adding a new record type is easy, because all its code
is in one place. With `switch`, adding a new operation is easy, because no record has to change.

## 14. Annotations

### What an annotation does

An annotation adds information to a declaration, such as a class, method, field or parameter. By itself it doesn't
change what the code does. The compiler, a build tool or a framework reads it and reacts. The JDK defines a few
annotations that the compiler knows.

| Annotation | Effect |
|---|---|
| `@Override` | error if the method doesn't override or implement anything |
| `@Deprecated` | warning where the element is used; has `since` and `forRemoval` |
| `@SuppressWarnings` | hides the named warnings, such as `"unchecked"` |
| `@FunctionalInterface` | error if the interface doesn't have exactly one abstract method |

`@FunctionalInterface` is optional. An interface with one abstract method can be used for a lambda without it. The
annotation protects against a second abstract method that somebody adds later. The next example does not compile,
because `Converter` has two abstract methods.

```java error
@FunctionalInterface
interface Converter {
    String convert(String text);
    String reverse(String text);
}
```

### Declaring an annotation

An annotation type is declared with `@interface`. Its elements look like methods without parameters and can have a
default value. The allowed types are primitive types, `String`, `Class`, enums, other annotations, and
one-dimensional arrays of these. `Integer`, `List` and `Object` are not allowed. A value has to be known at compile
time, such as a constant expression, a class literal or an enum constant, and can never be `null`. An element
without a default has to be given at every use.

If the element is called `value` and is the only one that is set, its name can be left out: `@Info("text")` means
`@Info(value = "text")`. For an array element with one value, the braces can be left out, too.

### Retention and target

`@Retention` decides how long an annotation is kept. `SOURCE` means that the compiler drops it, as with
`@Override`. `CLASS` means that it is stored in the class file, but not available by reflection. `RUNTIME` means
that a program can read it by reflection. The default without `@Retention` is `CLASS`. Forgetting `RUNTIME` is a
typical mistake: the annotation is in the source code, but reflection doesn't find it.

```java
import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@interface Info {
    String value();
    int priority() default 1;
}

@Info("checks orders")
class OrderCheck { }

Info info = OrderCheck.class.getAnnotation(Info.class);
System.out.println(info.value() + " " + info.priority());
System.out.println(String.class.getAnnotation(Info.class));
```
```output
checks orders 1
null
```

The types for declaring annotations are in the package `java.lang.annotation`, which has to be imported. `@Target`
limits the places where an annotation may be written. In the example, `@Info` is allowed on types and methods, and
using it on a field is a compile-time error. `getAnnotation` returns `null` if the element doesn't have the
annotation.

By default, the same annotation can be used only once on one element. An annotation type marked with `@Repeatable`
can be used several times. A class doesn't inherit the annotations of its superclass, unless the annotation type is
marked with `@Inherited`. `@Inherited` works only for annotations on classes: annotations on interfaces or on
overridden methods are never inherited.
