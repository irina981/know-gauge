---
title: Classes, Objects and Inheritance
pdf: Java Guide - 03 Classes and Inheritance.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Classes, Objects and Inheritance

This chapter explains how Java programs are built from classes: how objects are created and initialized, who may
access their members, how methods are overloaded and overridden, and how classes are combined through inheritance,
nesting and composition.

**In this chapter:**

- Objects, references and null
- Fields and methods
- Constructors
- Initialization order
- Static members
- Packages, access and encapsulation
- Overloading and varargs
- Inheritance and casts
- Overriding and dynamic dispatch
- Hiding of fields and static methods
- Abstract and final classes
- The methods of Object
- Nested classes
- Immutable classes and composition

## 1. Objects, references and null

### Creating an object

A class describes the state (fields) and the behaviour (methods) of a kind of object. An object is one instance of
a class, created at run time. The expression `new Account()` allocates memory for the object, sets its fields to
their default values, runs the initializers and the constructor, and returns a reference to the new object. A
variable of a class type never holds the object itself, only a reference to it or `null`.

Assigning one reference variable to another copies the reference, not the object. In the next example `a` and `b`
refer to the same `Account`, so a change made through `b` is visible through `a`. Only one object is created,
because `new` is executed only once.

```java
class Account { int balance; }

Account a = new Account();
Account b = a;
b.balance = 50;
System.out.println(a.balance);
System.out.println(a == b);
System.out.println(a == new Account());
```
```output
50
true
false
```

For two references, the operator `==` answers whether both refer to the same object (or both are `null`). It never
looks at the fields. Two separately created `Account` objects with the same balance are therefore not `==`.
Comparing the content is the job of the method `equals`.

### The null reference

The literal `null` is a reference that refers to no object. It can be assigned to a variable of any reference type,
but not to a variable of a primitive type. Reading a field or calling an instance method through a `null` reference
throws a `NullPointerException`. Comparing with `null`, passing `null` to a method and concatenating it to a string
are all allowed.

`null` is not an object and has no class. The expression `null instanceof Account` is `false`, and `null` can be
cast to every reference type without an exception. A method declared with a class as its return type may return
`null`, so the declared type says which object to expect, not that there is an object.

> Common mistake: declaring a variable and expecting an object. The declaration `Account account;` creates no
> `Account`. As a local variable, `account` has no value until something is assigned, and as a field it is `null`.

### Ways to get an object

Most objects are created with `new`, but some are created without it. A string literal gives a `String` object, an
array initializer such as `{1, 2}` creates an array, and boxing gives an `Integer`. Factory methods such as
`List.of` hide the `new` inside. Creating an array with `new Account[3]` creates one array object with three `null`
elements and no `Account` at all. No `Account` constructor runs until the program calls `new Account()`.

## 2. Fields and methods

### Instance variables and class variables

A field declared without `static` is an instance variable: every object has its own copy. A field declared with
`static` is a class variable: there is exactly one, shared by all objects of the class. Fields that are not
assigned get a default value: `0` for numbers, `false` for `boolean`, the character with code 0 for `char` and
`null` for references. Local variables inside methods get no default value and must be assigned before they are
read.

A field can have an initializer, for example `private int size = 10;`. The initializer runs for every new object,
before the body of the constructor. It may call methods and use fields declared earlier. A field initializer can't
use the simple name of an instance field that is declared further down in the class. The compiler reports an
illegal forward reference. A class with `int area = width * 2;` followed by `int width = 5;` therefore does not
compile, while the reverse order works.

### The keyword this

Inside an instance method or a constructor, `this` is a reference to the current object. The most frequent use is a
parameter that has the same name as a field: the simple name means the parameter, and `this.name` means the field.
`this` can also be passed to another method or returned, which allows calls to be chained. There is no `this` in a
`static` method, and using it there is a compile-time error.

A common mistake is to write `name = name;` in a constructor whose parameter is also called `name`. The code
compiles, but the parameter is assigned to itself, and the field keeps its default value `null`. The correct
statement is `this.name = name;`. In the example, the field `age` is right, because its parameter has a different
name.

```java
class Person {
    String name;
    int age;
    Person(String name, int years) {
        name = name;
        age = years;
    }
}

Person p = new Person("Ana", 30);
System.out.println(p.name + " " + p.age);
```
```output
null 30
```

### Method signatures

The signature of a method consists of its name and the types of its parameters in order. The return type, the names
of the parameters, the modifiers and the `throws` clause are not part of the signature. A class can't declare two
methods with the same signature, so `int size()` and `long size()` in one class do not compile, although their
return types differ. A field and a method may have the same name, because Java can always tell a call from a field
access.

## 3. Constructors

### Declaring a constructor

A constructor has the same name as its class and no return type, not even `void`. It is called by `new`, by another
constructor of the same class with `this(...)`, or by a constructor of a direct subclass with `super(...)`. A
constructor can have any access modifier, but it can't be `static`, `final` or `abstract`. Constructors are not
inherited: a subclass doesn't get the constructors of its superclass.

> Common mistake: writing `void Point(int x)` in the class `Point`. This is an ordinary method that happens to have
> the name of the class. The class still has only its default constructor, so `new Point(3)` does not compile.

### The default constructor

If a class declares no constructor at all, the compiler adds a default constructor. It has no parameters, it calls
`super()`, and it has the same access as the class: `public` for a `public` class. As soon as a class declares any
constructor, the compiler adds none. The following example does not compile, because `Point` has a constructor with
two parameters and therefore no constructor without parameters.

```java error
class Point {
    int x, y;
    Point(int x, int y) { this.x = x; this.y = y; }
}

Point origin = new Point();
```

The term no-argument constructor means any constructor without parameters, also one written by hand. The term
default constructor means only the one that the compiler adds. The difference matters when a constructor with
parameters is added to an existing class: the default constructor disappears, and all code that used `new Point()`
stops compiling.

### Calling another constructor with this(...)

A constructor can call another constructor of the same class with `this(...)`. In Java 21 the call has to be the
first statement of the constructor. This keeps the real work in one constructor, while the others only supply
default values. A class where constructors call each other in a circle does not compile (recursive constructor
invocation).

```java
class Timeout {
    final int seconds;
    final String reason;
    Timeout() { this(30); }
    Timeout(int seconds) { this(seconds, "none"); }
    Timeout(int seconds, String reason) {
        this.seconds = seconds;
        this.reason = reason;
    }
}

Timeout t = new Timeout();
System.out.println(t.seconds + " " + t.reason);
```
```output
30 none
```

The arguments of `this(...)` and `super(...)` are evaluated before the object is initialized. They can't use
`this`, an instance field or an instance method of the object being created. They can use parameters, static fields
and static methods. A static helper method is the usual way to compute or check an argument before the call.

### Calling the superclass with super(...)

Every constructor, except the one of `Object`, runs a constructor of the superclass first. If a constructor starts
with neither `this(...)` nor `super(...)`, the compiler inserts `super()` without arguments. If the superclass has
no accessible constructor that can be called without arguments, the class does not compile. The class `Dog` below
fails for this reason, although its constructor doesn't mention the superclass at all.

```java error
class Animal {
    final String name;
    Animal(String name) { this.name = name; }
}
class Dog extends Animal {
    Dog() { System.out.println("new dog"); }
}
```

The fix for `Dog` is an explicit call such as `super("dog")` as the first statement. A constructor can contain
either `this(...)` or `super(...)`, never both, because each of them has to be the first statement in Java 21. In a
chain of `this(...)` calls, only the last constructor of the chain calls the superclass, so the superclass
constructor runs exactly once per object.

### Private constructors and factory methods

A `private` constructor can be called only inside the same top-level class. It is used for utility classes that
should never be instantiated, and for classes that hand out objects through static factory methods. A factory
method has a name that explains its purpose, may return an existing object, and may return an object of a subclass.
A constructor can do none of these: `new` always gives a new object of exactly the named class. In the example,
`black()` returns the same object every time, and `gray(9)` creates a new one for each call.

```java
class Color {
    private static final Color BLACK = new Color(0, 0, 0);
    final int red, green, blue;
    private Color(int r, int g, int b) { red = r; green = g; blue = b; }
    static Color black() { return BLACK; }
    static Color gray(int level) { return new Color(level, level, level); }
}

System.out.println(Color.black() == Color.black());
System.out.println(Color.gray(9) == Color.gray(9));
```
```output
true
false
```

## 4. Initialization order

### The order for one object

When `new` creates an object of a class whose superclass is only `Object`, the steps are always the same. First all
fields get their default values. Then the superclass constructor runs. After that the field initializers and
instance initializer blocks run from top to bottom in the order of the source code. The rest of the constructor
body runs last.

An instance initializer block is a block in braces directly in the class body. It runs for every object, whichever
constructor is used. When a constructor starts with `this(...)`, the initializers don't run twice: they run once,
directly after the call of the superclass constructor.

```java
class Report {
    int a = log("field a");
    { log("block"); }
    int b = log("field b");
    Report() { log("constructor"); }
    static int log(String step) {
        System.out.println(step);
        return 1;
    }
}

new Report();
```
```output
field a
block
field b
constructor
```

### Static initialization

A static initializer block, written `static { ... }`, and the initializers of static fields run once, when the
class is initialized. They run in the order of the source code. The class is initialized before the first object of
it is created, so all static steps come before the instance steps. Creating a second object repeats only the
instance steps: the static block runs once, however many objects are created.

### Superclass and subclass

With inheritance, the superclass is always initialized first. For the first object of a subclass, the order is:
static part of the superclass, static part of the subclass, instance initializers and constructor of the
superclass, instance initializers and constructor of the subclass. The example prints the number of each step.

```java
class Base {
    static { System.out.println("1 static Base"); }
    { System.out.println("3 instance Base"); }
    Base() { System.out.println("4 constructor Base"); }
}
class Derived extends Base {
    static { System.out.println("2 static Derived"); }
    { System.out.println("5 instance Derived"); }
    Derived() { System.out.println("6 constructor Derived"); }
}

new Derived();
```
```output
1 static Base
2 static Derived
3 instance Base
4 constructor Base
5 instance Derived
6 constructor Derived
```

### What triggers class initialization

A class is initialized when the first of these things happens: an object of the class is created, a static method
of it is called, a static field of it is assigned or read, or a subclass is initialized. Reading a compile-time
constant is an exception: a `static final` field of a primitive type or `String` with a constant expression as its
initializer is copied into the calling code, and the class isn't initialized.

Declaring a variable of a type, creating an array of the type and the class literal `Config.class` don't initialize
a class. In the example, only the last line initializes `Config`, because `MAX` is a compile-time constant and
`start` is not: its type is `Integer`, neither a primitive type nor `String`.

```java
class Config {
    static final int MAX = 100;
    static final Integer start = 5;
    static { System.out.println("Config initialized"); }
}

System.out.println(Config.MAX);
Config[] configs = new Config[2];
System.out.println(Config.class.getName());
System.out.println(Config.start);
```
```output
100
Config
Config initialized
5
```

If a static field of a superclass is read through the name of a subclass, only the class that declares the field is
initialized. If a static initializer throws a `RuntimeException`, the first use of the class fails with an
`ExceptionInInitializerError`, and every later attempt to use the class fails with a `NoClassDefFoundError`.

### Calling an overridable method in a constructor

A constructor should not call a method that a subclass can override. The superclass constructor runs before the
field initializers of the subclass, but the overriding method of the subclass is already used. That method then
sees the default values of the subclass fields. In the example, `Child` first prints `null`, although `name` has an
initializer.

```java
class Parent {
    Parent() { describe(); }
    void describe() { System.out.println("parent"); }
}
class Child extends Parent {
    private String name = "child";
    @Override void describe() { System.out.println(name); }
}

new Child().describe();
```
```output
null
child
```

The first line of output comes from the constructor of `Parent`, the second one from the explicit call after the
object is complete. `private`, `static` and `final` methods are safe to call in a constructor, because no subclass
can replace them, as long as they don't call an overridable method themselves.

## 5. Static members

### Static fields

A `static` field belongs to the class and not to an object. It exists even when no object of the class has been
created. The recommended access is through the class name, such as `Ticket.created`. Access through an object, such
as `ticket.created`, compiles but is misleading, because the field is the same for all objects. If every
constructor of `Ticket` runs `created++`, the field counts all tickets of the program.

A constant is declared as `static final` and by convention named in capitals with underscores, such as `MAX_SIZE`.
`final` protects only the variable: a `static final int[]` can't refer to another array, but its elements can still
be changed by everyone who can access it.

### Static methods

A `static` method is called without an object. It can use static members directly, but it has no `this`, so it
can't use instance fields or instance methods by their simple names. It needs a reference to an object for that. A
static method `print` that contains `System.out.println(text);` with an instance field `text` does not compile: the
compiler says that a non-static variable can't be referenced from a static context.

The method `main` is `static`, because the JVM calls it without creating an object of the class. This is why a
beginner's `main` often fails to compile when it calls a non-static method of the same class. The opposite
direction is always possible: an instance method may use static fields and call static methods by their simple
names.

### Calling a static method through null

For a static method, the compiler uses only the declared type of the expression before the dot. The value of the
expression is not used, so a call through a `null` reference works and throws no `NullPointerException`. The
following program prints `ready`.

```java
class Printer {
    static String status() { return "ready"; }
}

Printer printer = null;
System.out.println(printer.status());
```
```output
ready
```

### Utility classes and static imports

A utility class contains only static members. `Math`, `Arrays` and `Collections` are examples. Such a class usually
is `final` and has a `private` constructor, so nobody creates an object of it. A static import makes static members
usable without the class name: after `import static java.lang.Math.max;` the call `max(3, 7)` compiles. A static
import works for static fields and methods, not for instance members.

## 6. Packages, access and encapsulation

### Packages and imports

A package groups related classes and gives them a namespace. The declaration `package com.shop.order;` has to be
the first statement of the file, before all imports. The full name of the class `Invoice` in it is
`com.shop.order.Invoice`. Classes without a package declaration are in the unnamed package. Classes in a named
package can't import classes from the unnamed package.

An import only shortens names. It doesn't load a class, and it doesn't make the program larger. The package
`java.lang` is imported automatically, so `String` and `Math` need no import, and neither do classes of the same
package. The import `java.util.*` covers all public types directly in `java.util`, but not the types in subpackages
such as `java.util.function`. For access rules a "subpackage" has no special relation to its parent package.

If two imported packages contain a class with the same name, using the simple name is ambiguous. `java.util.Date`
and `java.sql.Date` are a well-known pair. A single-type import such as `import java.util.Date;` wins over a class
of the same name from an import with `*`. When a file needs both classes, one of them is written with its full
name.

### The four access levels

Java has four access levels but only three keywords. The fourth level, package-private, is what a member gets when
no modifier is written. There is no keyword for it: `default` means something else.

| Modifier | Same class | Same package | Subclass in another package | Everywhere |
|---|---|---|---|---|
| `private` | yes | no | no | no |
| none (package-private) | yes | yes | no | no |
| `protected` | yes | yes | yes, with a restriction | no |
| `public` | yes | yes | yes | yes |

`protected` gives more access than package-private: it includes the whole package and adds subclasses in other
packages. A member that only subclasses may use, but not the other classes of the package, can't be expressed in
Java.

A top-level class can be only `public` or package-private. A `private` or `protected` top-level class does not
compile. A nested class is a member and can have all four levels. A file can contain several top-level classes, but
at most one of them may be `public`, and the file has to have the name of that class.

A `public` member of a package-private class is not automatically visible to other packages, because code there
can't name the class. In a program with modules one more condition applies: a `public` class is accessible in other
modules only if its module exports the package.

### Private means private to the class

`private` restricts access to the class, not to the object. A method of `Money` may read the private fields of
another `Money` object, which is useful in `equals` and in comparisons. Nested classes and their outer class can
also access each other's private members.

### The restriction of protected

A subclass in another package may use a `protected` instance member only through a reference of its own type or of
one of its subclasses. Assume that `Shape` in package `a` has `protected int id`, and `Circle` in package `b`
extends `Shape`. Inside `Circle`, the expressions `id`, `super.id` and `otherCircle.id` compile. The expression
`shape.id` with a variable of type `Shape` does not compile in `Circle`: the compiler reports that `id` has
protected access.

### Encapsulation

Encapsulation means that a class hides its data and offers methods that keep the data valid. Fields are `private`,
and every change goes through a method that can check it. A `public` field can be set to any value by any code, and
it can't be renamed or calculated later without changing all callers. Getters and setters for every field give
little protection: a setter without a check is nearly the same as a public field.

> Common mistake: returning a private mutable object from a getter. A method `List<String> getNames() { return
> names; }` gives the caller the real list, and the caller can add or remove elements without any check. Returning
> a copy or an unmodifiable view keeps the control inside the class.

## 7. Overloading and varargs

### What counts as an overload

Methods of a class are overloaded when they have the same name but different parameter lists: another number of
parameters, other types, or another order of types. Constructors can be overloaded too. A different return type
alone is not enough, and neither are different parameter names. The methods `int parse(String text)` and `long
parse(String value)` can't be in the same class, because both have the signature `parse(String)`.

### The three phases of overload resolution

The compiler, not the JVM, decides which overload is called. It uses the declared types of the arguments and
searches in three phases. It stops at the first phase that finds an applicable method.

1. Phase 1 allows only subtyping and primitive widening, such as `int` to `long`.
2. Phase 2 also allows boxing and unboxing, such as `int` to `Integer`.
3. Phase 3 also allows methods with a variable number of arguments.

In the example, the argument is an `int`. The method with `long` wins in phase 1, because widening needs no boxing.
The methods with `Integer` and with `int...` are never considered, although they look like a closer match.

```java
String kind(long value) { return "long"; }
String kind(Integer value) { return "Integer"; }
String kind(int... values) { return "int..."; }

System.out.println(kind(5));
System.out.println(kind(5, 6));
System.out.println(kind(Integer.valueOf(5)));
```
```output
long
int...
Integer
```

For an argument of type `Integer` and the overloads `f(Object)` and `f(int)`, the compiler chooses `f(Object)`. An
`Integer` is an `Object` by subtyping, which belongs to phase 1, while unboxing to `int` belongs to phase 2. For an
argument of type `char` and the overloads `f(int)` and `f(Character)`, it chooses `f(int)` for the same reason.

Widening followed by boxing is not possible in one step. A method `f(Long)` can't be called with `f(5)`: an `int`
can be boxed to `Integer` or widened to `long`, but not turned into a `Long`. Boxing followed by a reference
widening is possible, so `f(Object)` and `f(Number)` accept the argument `5`.

### The most specific method

If one phase finds several applicable methods, the compiler takes the most specific one. A method is more specific
if its parameter types are subtypes of those of the other method. The argument `null` fits every reference type, so
for the overloads `show(Object)` and `show(String)` the call `show(null)` selects `show(String)`.

```java
String show(Object value) { return "Object"; }
String show(String value) { return "String"; }

Object text = "hello";
System.out.println(show(null));
System.out.println(show("hello"));
System.out.println(show(text));
System.out.println(show((Object) "hello"));
```
```output
String
String
Object
Object
```

The third call of `show` selects `show(Object)`, although the variable refers to a `String` at run time. Overloads
are chosen by the declared type of the variable `text`, which is `Object`. The run-time type of an argument never
influences the choice of an overload.

If no applicable method is more specific than the others, the call is ambiguous and does not compile. For the
overloads `send(String)` and `send(Integer)`, the call `send(null)` is ambiguous, because neither `String` nor
`Integer` is a subtype of the other. A cast such as `send((String) null)` makes the call unambiguous.

### Varargs

A variable arity parameter is written with three dots, such as `int... numbers`. Inside the method it is an
ordinary array. The caller may pass any number of values, including none, or an existing array. With no values the
method receives an empty array, not `null`. A method can have only one such parameter, and it has to be the last
one.

```java
int count(String label, int... numbers) { return numbers.length; }

System.out.println(count("none"));
System.out.println(count("three", 1, 2, 3));
System.out.println(count("array", new int[] {7, 8}));
```
```output
0
3
2
```

For a parameter `Object... values`, an array argument is treated differently depending on its element type. A
`String[]` is an `Object[]`, so its elements become the values. An `int[]` is not an `Object[]`, so the whole array
becomes one single value. With `new String[] {"a", "b"}` the method sees `values.length == 2`, and with `new int[]
{1, 2}` it sees `values.length == 1`.

> Common mistake: calling a method with a parameter `String... names` as `print(null)`. The compiler gives a
> warning and passes `null` as the array itself, so `names.length` throws a `NullPointerException`. To pass one
> element that is `null`, write `print((String) null)`.

## 8. Inheritance and casts

### Extending a class

The keyword `extends` makes a class a subclass of exactly one other class. Java has single inheritance of classes:
a class can't extend two classes. A class without `extends` extends `java.lang.Object`. Inheritance expresses an
"is a" relation: a `Car` is a `Vehicle`, so a `Car` can be used wherever a `Vehicle` is expected.

A subclass inherits the `public` and `protected` members of its superclass, and the package-private members if both
classes are in the same package. Private members and constructors are not inherited. The private fields still exist
in every subclass object, because the superclass part of the object needs them. Only direct access by name is
impossible.

### Using super

The keyword `super` has two uses. `super(...)` calls a constructor of the superclass. `super.method()` calls the
version of a method that the superclass has, even if the current class overrides it. This is useful when a subclass
wants to extend the behaviour and not to replace it: `return "INFO " + super.format(message);` adds a prefix to the
result of the inherited method. `super.super.method()` is not valid Java, so a class can't skip its direct
superclass.

### Declared type and run-time type

A reference has a declared type (also called static type), which the compiler knows, and it refers to an object
with a run-time class. After `Vehicle v = new Car();` the declared type of `v` is `Vehicle` and the run-time class
of the object is `Car`. The declared type decides which members may be used. If only `Car` declares a method
`openTrunk()`, the call `v.openTrunk()` does not compile, although the object has this method.

### Upcasts and downcasts

An upcast converts a reference to a supertype. It always succeeds and needs no cast operator. A downcast converts a
reference to a subtype. It needs an explicit cast and is checked at run time: if the object isn't an instance of
the target type, the JVM throws a `ClassCastException`. A cast never changes the object, it only changes the type
through which the object is seen. If `v` has the declared type `Vehicle` and refers to a `Truck`, the cast `(Car)
v` compiles but throws, because a `Truck` is not a `Car`.

A cast that can never succeed is already rejected by the compiler. `String` and `Integer` are unrelated classes, so
a `String` variable can't be cast to `Integer`. Going through `Object`, as in `(Integer) (Object) text`, compiles
and fails at run time with a `ClassCastException`.

A cast from a class to an interface that the class doesn't implement compiles if the class isn't `final`, because a
subclass could implement the interface. If the class is `final` and doesn't implement the interface, the cast is a
compile-time error.

### The instanceof operator

The classic form `v instanceof Car` is `true` if `v` refers to an object of `Car` or of any subclass of `Car`. It
is `false` for `null`, so no separate null check is needed before a cast. The operator tests the run-time class of
the object and not the declared type of the variable.

```java
class Vehicle { }
class Car extends Vehicle { }
class Taxi extends Car { }

Vehicle v = new Taxi();
System.out.println(v instanceof Car);
System.out.println(v.getClass() == Car.class);
System.out.println(v.getClass() == Taxi.class);
v = null;
System.out.println(v instanceof Vehicle);
```
```output
true
false
true
false
```

The comparison `v.getClass() == Car.class` is stricter than `instanceof`. It is `true` only for objects of exactly
that class, not for objects of subclasses, and it throws a `NullPointerException` when `v` is `null`.

## 9. Overriding and dynamic dispatch

### Dynamic dispatch

A subclass overrides an instance method when it declares a method with the same signature as an inherited one.
Which version runs is decided at run time by the class of the object, not by the declared type of the variable.
This is called dynamic dispatch, and it is the basis of polymorphism: one call works for objects of many classes.
In the example, the variable `shape` always has the declared type `Shape`, but each call prints the area of the
actual object.

```java
class Shape { double area() { return 0; } }
class Square extends Shape {
    @Override double area() { return 9; }
}
class Rectangle extends Shape {
    @Override double area() { return 10; }
}

for (Shape shape : new Shape[] {new Square(), new Rectangle(), new Shape()})
    System.out.print(shape.area() + " ");
```
```output
9.0 10.0 0.0
```

Dynamic dispatch also applies to calls inside the superclass. If a method of `Shape` calls `area()`, the version of
the actual object runs, even though the calling code is written in `Shape`. A call with `super.` is the exception:
it always runs the version of the superclass.

### The rules for an overriding method

An overriding method has to follow several rules, which the compiler checks. They guarantee that code written for
the superclass works with objects of the subclass.

| Part of the method | Rule for the overriding method |
|---|---|
| Name and parameter types | the same; other parameter types make an overload |
| Return type | the same, or a subtype for reference types |
| Access | the same or more access, never less |
| Checked exceptions | the same, narrower, fewer or none, never new or broader |
| Unchecked exceptions | no restriction |
| `static`, `final`, `private` methods | can't be overridden |

The rule about access means that a `protected` method can be overridden as `protected` or `public`, but not as
package-private or `private`. This explains a frequent error: `toString` is `public` in `Object`, so a class that
declares `String toString()` without `public` does not compile. The compiler says that the class is attempting to
assign weaker access privileges.

### Covariant return types

An overriding method may return a more specific reference type than the overridden method. This is a covariant
return type. If `Document` declares `Document copy()`, its subclass `Letter` may override it as `Letter copy()`. A
caller with a variable of type `Letter` then needs no cast to use the members of `Letter`. For primitive types the
return type has to be identical: `int` can't be overridden with `long` or `short`.

### Exceptions in overriding methods

If a method declares `throws IOException`, an overriding method may declare `IOException`, a subclass such as
`FileNotFoundException`, or no exception at all. It can't declare `Exception` or another checked exception such as
`InterruptedException`. Constructors follow another logic, because they don't override anything: a subclass
constructor has to handle or declare the checked exceptions of the `super(...)` call.

### The annotation @Override

The annotation `@Override` asks the compiler to check that the method really overrides or implements a method of a
supertype. It changes nothing at run time, and overriding works without it too. Its value is that a typing error or
a wrong parameter type becomes a compile-time error. The class below does not compile, because `equals(Tag)` does
not override `equals(Object)`: it is an overload.

```java error
class Tag {
    int id;
    @Override
    public boolean equals(Tag other) { return id == other.id; }
}
```

Without `@Override`, the class `Tag` would compile, but collections would ignore its `equals(Tag)`, because they
call `equals(Object)`. The annotation can also be used on methods that implement an interface method. It is an
error on fields, constructors and static methods that only hide another method.

### Overloading and overriding together

A call is resolved in two steps. The compiler first chooses the signature from the declared types. The JVM then
chooses the implementation of this signature from the class of the object. In the example, the declared type of the
argument is `Object`, so the compiler chooses `accept(Object)`. `Special` overrides only `accept(Object)`, and this
version runs. The overload `accept(String)` isn't considered, although the argument is a string at run time.

```java
class General {
    String accept(Object o) { return "general object"; }
    String accept(String s) { return "general string"; }
}
class Special extends General {
    @Override String accept(Object o) { return "special object"; }
}

General g = new Special();
Object argument = "text";
System.out.println(g.accept(argument));
System.out.println(g.accept("text"));
```
```output
special object
general string
```

## 10. Hiding of fields and static methods

### Fields are not overridden

A subclass that declares a field with the same name as a field of its superclass hides it. The object then has two
fields. The declared type of the expression decides which one is used, because fields are never dispatched
dynamically. In the example the same object gives two different names, depending on the type of the reference.

```java
class Parent {
    String name = "parent";
    String getName() { return name; }
}
class Child extends Parent {
    String name = "child";
}

Child child = new Child();
Parent parent = child;
System.out.println(child.name + " " + parent.name);
System.out.println(((Parent) child).name + " " + child.getName());
```
```output
child parent
parent parent
```

The method `getName` is declared in `Parent`, so the simple name `name` in it means the field of `Parent`. This is
true even when the method is called on a `Child`. Inside `Child`, the hidden field can be reached with
`super.name`. The hiding field may have a completely different type. A constructor parameter or an overridden
method is a clearer way to give a subclass another value.

### Static methods are hidden

A static method of a subclass with the same signature as a static method of the superclass hides it. The declared
type decides which method is called. Assume that `Parent` and its subclass `Child` both declare `static String
type()`, and that `p` was declared as `Parent p = new Child();`. The call `p.type()` runs the method of `Parent`.
If both methods were instance methods, it would run the method of `Child`.

An instance method can't override a static method, and a static method can't hide an instance method. Both cases
are compile-time errors when the signatures are the same. Static methods are inherited: if `Child` declared no
method `type`, the call `Child.type()` would run the method of `Parent`.

### Private methods

A `private` method is not inherited, so it can't be overridden. A subclass may declare a method with the same
signature, and the two methods are independent. Assume that `Engine` has `private String check()` and a method
`start()` that calls `check()`, and that the subclass `TurboEngine` declares its own `check()`. The call `new
TurboEngine().start()` runs the private method of `Engine`. The annotation `@Override` on `TurboEngine.check` would
be a compile-time error.

If the method `check` in `Engine` were package-private or `protected` instead, `TurboEngine.check` would override
it, and `start` would run the version of `TurboEngine`. A package-private method can be overridden only by classes
in the same package. A class in another package that declares the same signature creates a new, independent method.

## 11. Abstract and final classes

### Abstract classes and methods

An abstract class is declared with `abstract` and can't be instantiated. An abstract method has no body, only a
semicolon, and has to be implemented by subclasses. A class that contains an abstract method has to be declared
`abstract` itself. The reverse isn't necessary: an abstract class may have no abstract method at all, just to
prevent that objects of it are created.

An abstract class can have fields, constructors, static methods and normal methods with a body. Its constructor
can't be called with `new`, but it runs as part of creating a subclass object. For this reason a `protected`
constructor is usual. A variable of an abstract type is allowed and refers to an object of a concrete subclass.

If `Payment` is an abstract class, the expression `new Payment()` does not compile, but `Payment p = new
CardPayment();` does. The first concrete (non-abstract) subclass has to implement all inherited abstract methods.
If one is missing, the subclass doesn't compile unless it is declared `abstract` too.

### The template method pattern

An abstract class is a good place for an algorithm whose steps differ in the subclasses. The method with the
algorithm is implemented once in the abstract class and is often `final`. It calls abstract methods, and dynamic
dispatch runs the versions of the subclass. In the example `Export.run` fixes the order, and `CsvExport` supplies
only one step.

```java
abstract class Export {
    final String run() { return "begin;" + body() + ";end"; }
    protected abstract String body();
}
class CsvExport extends Export {
    @Override protected String body() { return "a,b,c"; }
}

System.out.println(new CsvExport().run());
```
```output
begin;a,b,c;end
```

### Forbidden combinations

Some modifiers contradict `abstract`. A method can't be `abstract` and `final`, because it would have to be
overridden and couldn't be. `abstract` with `private` or with `static` is forbidden too, because such methods can't
be overridden. A class can't be both `abstract` and `final`. All of these are compile-time errors.

A subclass may override a concrete method with an abstract one. For example, an abstract class can declare `public
abstract String toString();` to force every concrete subclass to write its own `toString`, although `Object`
already has an implementation.

### Final methods and classes

A `final` method can't be overridden, but it can be inherited and overloaded. A `final` class can't be extended, so
none of its methods can be overridden. `String`, `Integer` and the other wrapper classes are `final`. A declaration
such as `class LoudString extends String` therefore does not compile.

A class whose constructors are all `private` can't be extended by other top-level classes either, because a
subclass constructor has to call a superclass constructor. Classes nested inside it can still extend it. Declaring
such a class `final` states the intention clearly.

### Final fields

A `final` instance field has to be assigned exactly once in every constructor path: in its declaration, in an
instance initializer, or in each constructor. A final field without an initializer in the declaration is called a
blank final. A constructor that forgets to assign it does not compile. A method can't assign it, even if it is
called only by the constructor. A constructor that starts with `this(...)` must not assign it, because the called
constructor already did.

The keyword `final` means different things in different places: on a variable it forbids a second assignment, on a
method it forbids overriding, and on a class it forbids subclasses. It never makes an object unchangeable.

## 12. The methods of Object

### What every class inherits

Every class is a direct or indirect subclass of `java.lang.Object`, and arrays are objects too. `Object` declares
`equals`, `hashCode`, `toString`, `getClass`, `clone`, `finalize`, `notify`, `notifyAll` and three versions of
`wait`. `getClass`, `notify`, `notifyAll` and `wait` are `final`. `clone` and `finalize` are `protected`.
`finalize` is deprecated for removal and should not be used.

### toString

`toString` returns a text for people, mostly for logs and debugging. The version of `Object` returns the class
name, an `@` and the hash code in hexadecimal, for example `Point@1b6d3586`. `println` and string concatenation
call `toString` automatically. For a `null` reference they produce the text `null` and don't call a method.

Arrays don't override `toString`. Printing an `int[]` shows something like `[I@7852e922`, where `[I` is the
internal class name of an `int` array. A `toString` method should have no side effects and should not contain
passwords, because its result often ends up in log files.

### The equals contract

The method `equals` of `Object` compares references: `a.equals(b)` is the same as `a == b`. A class with a value,
such as an amount or a coordinate, overrides it to compare the content. The contract of `equals` has five rules for
non-null references.

- Reflexive: `x.equals(x)` is `true`.
- Symmetric: `x.equals(y)` gives the same result as `y.equals(x)`.
- Transitive: if `x` equals `y` and `y` equals `z`, then `x` equals `z`.
- Consistent: repeated calls give the same result as long as the compared data doesn't change.
- `x.equals(null)` is `false` and doesn't throw an exception.

A correct `equals` takes a parameter of type `Object`, returns `false` for `null` and for other classes, casts, and
compares the fields that make up the value. `Objects.equals(a, b)` compares two fields that may be `null`: it
returns `true` if both are `null` and `false` if only one is.

```java
final class Isbn {
    private final String code;
    private final int edition;
    Isbn(String code, int edition) { this.code = code; this.edition = edition; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Isbn)) return false;
        Isbn other = (Isbn) o;
        return edition == other.edition && Objects.equals(code, other.code);
    }
    @Override public int hashCode() { return Objects.hash(code, edition); }
}

System.out.println(new Isbn("123", 1).equals(new Isbn("123", 1)));
System.out.println(new Isbn("123", 1).equals(null));
```
```output
true
false
```

The comparison of fields depends on their type. Primitive fields except `float` and `double` are compared with
`==`. For `double`, `Double.compare(a, b) == 0` is the usual choice: unlike `==`, it treats `NaN` as equal to
itself and `0.0` as different from `-0.0`. References are compared with `equals` or `Objects.equals`. Array fields
need `Arrays.equals`, because the `equals` method of an array compares only the references.

### instanceof or getClass in equals

An `equals` method can test the type with `instanceof` or with `getClass() == o.getClass()`. With `instanceof`, an
object of a subclass can be equal to an object of the superclass. This is fine if the subclass doesn't add anything
to the comparison. If the subclass overrides `equals` and compares an additional field, symmetry is lost. For
example, a `Point` that uses `o instanceof Point` is equal to a `ColorPoint` with the same coordinates, but the
`ColorPoint` that uses `o instanceof ColorPoint` is not equal to the `Point`.

With `getClass()`, only objects of exactly the same class can be equal, so symmetry is kept. The price is that a
subclass without any new data is never equal to its superclass either. A `final` class avoids the question, because
it has no subclasses.

### The hashCode contract

`hashCode` returns an `int` that hash-based collections use to find an object quickly. Its contract has three
rules. The value must not change while the data used in `equals` doesn't change. Equal objects must have equal hash
codes. Unequal objects may have the same hash code, which is called a collision.

> Common mistake: overriding `equals` without `hashCode`. Two equal objects then usually have different hash codes,
> and a `HashSet` or `HashMap` doesn't find an object that is equal to a stored one. The compiler doesn't report
> this as an error.

A class `Key` that compares its `id` in `equals` but inherits `hashCode` from `Object` shows the effect. The call
`new Key(1).equals(new Key(1))` returns `true`, and a list finds an equal key, because it uses only `equals`. A
`HashSet` that contains `new Key(1)` almost always answers `false` to `contains(new Key(1))`.

A constant such as `return 1;` in `hashCode` is allowed by the contract, but it makes hash collections slow,
because all objects collide. `Objects.hash(a, b)` combines several fields, accepts `null` values and creates an
array for its arguments. `Objects.hashCode(a)` handles one value and returns 0 for `null`.
`System.identityHashCode(o)` returns the value that `Object.hashCode` would give, even if the class overrides
`hashCode`. Two different objects can have the same identity hash code, so it is not a unique identifier.

### clone

`Object.clone` creates a shallow copy: a new object of the same class, whose fields have the same values.
Referenced objects are shared, not copied. The method throws a `CloneNotSupportedException` if the class doesn't
implement the marker interface `Cloneable`. No constructor is called. For arrays, `clone` is `public` and throws no
checked exception. For own classes, a copy constructor or a static `copyOf` method is simpler and safer than
`clone`.

```java
int[][] original = {{1, 2}, {3, 4}};
int[][] copy = original.clone();
copy[0][0] = 99;
copy[1] = new int[] {5, 6};
System.out.println(original[0][0] + " " + original[1][0]);
```
```output
99 3
```

The array example shows what shallow means. The rows are shared, so the change of `copy[0][0]` is visible in the
original. The assignment to `copy[1]` replaces a reference only in the copy, so the original keeps its second row.

## 13. Nested classes

### Four kinds of nested classes

A nested class is declared inside another class. A nested class declared with `static` is a static nested class.
The other three kinds are inner classes: member classes without `static`, local classes and anonymous classes.

| Kind | Declared | Needs an outer object | Has a name |
|---|---|---|---|
| Static nested class | in a class, with `static` | no | yes |
| Inner member class | in a class, without `static` | yes | yes |
| Local class | in a block or method | only in a non-static context | yes |
| Anonymous class | in an expression | only in a non-static context | no |

The compiler creates a separate class file for every nested class. The file of `Node` in `Tree` is
`Tree$Node.class`. Anonymous classes get numbers, such as `Tree$1.class`. A nested class and its outer class can
use each other's `private` members.

### Static nested classes

A static nested class behaves like a top-level class that is placed in the namespace of another class. It has no
reference to an outer object and can't use the instance fields of the outer class directly. It is created with `new
Outer.Nested()`. Typical uses are helper types such as a node of a list or a builder. "Static" doesn't mean that
there is only one object: any number of instances can be created.

A builder is a common static nested class. `Pizza.Builder` collects the values for a `Pizza`, and its method
`build()` returns `new Pizza(this)`. This works with a `private` constructor in `Pizza` and with `private` fields
in `Builder`, because both classes are in the same top-level class. Other code can create a pizza only through the
builder.

### Inner member classes

An object of an inner class belongs to an object of the outer class and can use its instance members directly.
Outside of the outer class it is created with the syntax `outer.new Inner()`. If the inner class has a field with
the same name as the outer class, `this.name` means the inner field and `Outer.this.name` means the outer one.

```java
class Team {
    String name = "team";
    class Member {
        String name = "member";
        String both() { return name + " of " + Team.this.name; }
    }
}

Team team = new Team();
Team.Member member = team.new Member();
System.out.println(member.both());
```
```output
member of team
```

A call of `new Member()` in a static method of `Team` does not compile, because there is no outer object. This is a
frequent problem when a class is declared inside the class with the `main` method. Declaring the nested class as
`static` solves it. Since Java 16, an inner class may also declare static members, which was forbidden before,
except for constants.

An inner class that uses its outer object holds a hidden reference to it. As long as the inner object is reachable,
the outer object can't be garbage collected. A long-lived callback written as an inner class can keep a large outer
object in memory. A nested class that doesn't need the outer object should therefore be `static`.

### Local classes

A local class is declared inside a method, constructor or block and can be used only there. It can't have an access
modifier such as `private` or `public`, because its scope is the block. A local class can use the local variables
and parameters of the enclosing method, but only if they are `final` or effectively final. A variable is
effectively final if it is never assigned again after its initialization. If a method contains `int total = 1;
total++;` and a local class after it reads `total`, the code does not compile.

The reason for the rule is that the object of a local class can live longer than the method call. It gets a copy of
the variable's value, and a copy could not follow later changes.

### Anonymous classes

An anonymous class is declared and instantiated in one expression: `new Type() { ... }`. The type is either a class
to extend or an interface to implement, never both and never two interfaces. An anonymous class can have fields,
methods and instance initializer blocks. It can't have a constructor, because it has no name. The arguments in the
parentheses go to the constructor of the superclass: `new Greeter("Hello") { ... }` calls the constructor
`Greeter(String)`.

Inside an anonymous class, `this` means the anonymous object. In a lambda expression, `this` means the object of
the enclosing class. A lambda can replace an anonymous class only if the type is an interface with exactly one
abstract method. For an abstract class, or an interface with several abstract methods, a class is necessary.

A method added in an anonymous class can't be called through a variable of the supertype, because the declared type
doesn't have it. With `var` the variable gets the anonymous type itself, and the additional method can be called:
after `var c = new Object() { int next() { return 1; } };` the call `c.next()` compiles.

## 14. Immutable classes and composition

### Building an immutable class

An immutable object can't change after its construction. `String`, `Integer` and `BigDecimal` have this property.
Immutable objects can be shared between parts of a program and between threads without copying or locking, and they
are safe keys in a `HashMap`, because their hash code stays the same. A class becomes immutable with these steps.

1. Declare the class `final`, or make its constructors `private`, so no subclass can add mutable state.
2. Make all fields `private` and `final`.
3. Offer no method that changes a field.
4. Copy mutable arguments in the constructor, and don't hand out references to mutable fields.

The keyword `final` on the fields alone isn't enough. A `final` field of type `List` or `int[]` always refers to
the same object, but the content of this object can still change. The next class looks immutable and isn't, because
it keeps the array of the caller.

```java
final class Scores {
    private final int[] values;
    Scores(int[] values) { this.values = values; }
    int first() { return values[0]; }
}

int[] data = {10, 20};
Scores scores = new Scores(data);
data[0] = -1;
System.out.println(scores.first());
```
```output
-1
```

### Defensive copies

A defensive copy separates an object from the data of its caller. In `Scores`, the constructor should store
`values.clone()`, and a method that returns the array should return a copy as well. For lists, `List.copyOf(list)`
gives an unmodifiable copy that can be returned without another copy. If the argument is also validated, the copy
is made first and the copy is checked. Otherwise another thread could change the original between check and copy.

A defensive copy of a list copies only the references to the elements. If the elements are mutable, they can still
be changed from outside. A class with `List<StringBuilder>` is therefore not deeply immutable, even with
`List.copyOf`.

### Changing an immutable object

An immutable class offers methods that return a new object with a different value. The original object stays as it
is. A frequent naming pattern is `with...`. The result has to be used: calling such a method and ignoring its
return value has no effect, which is a typical mistake with `String` and other immutable classes.

```java
final class Price {
    private final int cents;
    private final String currency;
    Price(int cents, String currency) { this.cents = cents; this.currency = currency; }
    Price withCents(int value) { return new Price(value, currency); }
    @Override public String toString() { return cents + " " + currency; }
}

Price price = new Price(500, "EUR");
price.withCents(900);
System.out.println(price);
System.out.println(price.withCents(900));
```
```output
500 EUR
900 EUR
```

### Composition instead of inheritance

Composition means that a class holds another object in a field and uses it. It expresses "has a": a `Car` has an
`Engine`. Inheritance expresses "is a" and binds the subclass to details of the superclass. If a class only wants
to reuse code, composition is usually better, because the class decides which methods it offers, and the used
object can be replaced at run time.

A well-known problem of inheritance is a subclass that depends on how the superclass is implemented. The class
`CountingSet` wants to count all added elements. The inherited `addAll` calls `add` for every element, so each
element is counted twice.

```java
class CountingSet extends HashSet<String> {
    int added;
    @Override public boolean add(String s) { added++; return super.add(s); }
    @Override public boolean addAll(Collection<? extends String> c) {
        added += c.size();
        return super.addAll(c);
    }
}

CountingSet set = new CountingSet();
set.addAll(List.of("a", "b", "c"));
System.out.println(set.added);
```
```output
6
```

With composition the count is right. A class that has a private `Set` in a field, adds `c.size()` to its counter
and then calls `items.addAll(c)` counts 3 elements. This forwarding of calls is called delegation. The internal
calls of the `HashSet` don't come back to the outer class. A class with delegation also offers only the methods it
wants to offer, while a subclass of `HashSet` inherits all public methods.

### When inheritance fits

Inheritance fits when every object of the subclass can really replace an object of the superclass. This is the
substitution principle of Barbara Liskov. An example of a violation is a mutable `Square` that extends a mutable
`Rectangle`: code that sets the width to 5 and the height to 4 expects the area 20, but a square has to change both
sides together and gives 16.

The JDK has such a violation too. `java.util.Stack` extends `Vector`, so a stack inherits methods such as `add(int,
E)` and `remove(int)`, which can change elements in the middle. A class that isn't designed for inheritance is
better declared `final`.
