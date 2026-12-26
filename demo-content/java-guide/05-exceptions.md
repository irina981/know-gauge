---
title: Exceptions and Error Handling
pdf: Java Guide - 05 Exceptions.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Exceptions and Error Handling

This chapter describes how Java reports and handles problems at run time: the types of exceptions, the statements
that throw and catch them, how resources are closed safely, how to read a stack trace, and how to design error
handling that helps the people who have to find the cause of a problem.

**In this chapter:**

- What happens when an exception is thrown
- The Throwable hierarchy
- Checked and unchecked exceptions
- Common runtime exceptions and their causes
- throw and throws
- try, catch and multi-catch
- The finally block
- try-with-resources
- Stack traces
- Causes, chaining and translation between layers
- Custom exceptions
- Rethrowing and overriding
- Validating arguments and state
- Assertions, uncaught exceptions, cost and logging

## 1. What happens when an exception is thrown

### Leaving the normal flow

An exception is an object that describes a problem. When a `throw` statement runs, the normal flow of the program
stops at that point. The JVM looks for a matching `catch` clause, first in the current method, then in the method
that called it, and so on up the call stack. Every method without a matching `catch` ends at this point, after its
`finally` blocks have run, and returns no value. This process is called *stack unwinding* or *propagation*.

In the following example `Integer.parseInt` throws an exception inside `readAge`. The line that prints "parsed"
never runs, because the exception leaves `readAge` before that statement. The program continues in the `catch`
block of the caller.

```java
int readAge(String text) {
    int age = Integer.parseInt(text);
    System.out.println("parsed");
    return age;
}

try {
    int age = readAge("ten");
    System.out.println("age " + age);
} catch (NumberFormatException e) {
    System.out.println("not a number");
}
System.out.println("done");
```
```output
not a number
done
```

After a `catch` block has finished normally, execution goes on with the statement after the whole `try` statement.
Java never goes back to the place where the exception was thrown. There is no built-in "retry" or "resume": a
program that wants to try an operation again has to put the `try` statement inside a loop. Such a retry loop needs
an upper limit, and it should remember the last exception and throw it when every attempt has failed.

### Exceptions compared with return codes

A method can also report a problem with a special return value, for example `-1` from `String.indexOf` or `null`
from `Map.get`. A return code is easy to ignore, and the caller gets no information about the reason. An exception
can't be missed by accident: if nobody catches it, the thread ends. A special return value is still the better
choice when "no result" is a normal, expected answer, such as searching for a text that may not be there.

> Note: An exception is not a synonym for a bug. A missing file or a lost connection can happen in a correct
> program. An `ArrayIndexOutOfBoundsException`, on the other hand, nearly always means that the code is wrong.

## 2. The Throwable hierarchy

### The four important classes

Only objects of the class `java.lang.Throwable` and its subclasses can be thrown and caught. `Throwable` has two
direct subclasses that divide all problems into two groups: `Error` and `Exception`. `RuntimeException` is a
subclass of `Exception`, not of `Error`.

```text
Object
  Throwable
    Error                     serious problems, usually of the JVM
      VirtualMachineError     OutOfMemoryError, StackOverflowError
      LinkageError            NoClassDefFoundError, ExceptionInInitializerError
      AssertionError
    Exception
      IOException             FileNotFoundException, FileSystemException
      InterruptedException
      ReflectiveOperationException   ClassNotFoundException, NoSuchMethodException
      RuntimeException
        NullPointerException, IllegalArgumentException, ClassCastException, ...
```

`Throwable` itself defines everything the subclasses share: the detail message (`getMessage`), the cause
(`getCause`), the stack trace (`getStackTrace`, `printStackTrace`) and the suppressed exceptions (`getSuppressed`).
Most subclasses add no new methods at all. The type of an exception is the information that `catch` clauses use.

The method `toString` of a `Throwable` returns the full class name, and, if there is a message, a colon, a space
and the localized message. An exception without a message prints only its class name, and `getMessage` returns
`null` for it, not an empty string.

```java
System.out.println(new IllegalStateException("not open"));
System.out.println(new IllegalStateException());
System.out.println(new IllegalStateException().getMessage());
```
```output
java.lang.IllegalStateException: not open
java.lang.IllegalStateException
null
```

### Error

An `Error` signals a serious problem that a normal application should not try to handle. The JVM throws an
`OutOfMemoryError` when it can't allocate an object, and a `StackOverflowError` when the call stack of a thread is
full, typically because of endless recursion. `catch (Exception e)` doesn't catch an `Error`, because `Error` is
not a subclass of `Exception`.

An `Error` can technically be caught, because it is a `Throwable`. The next example catches a `StackOverflowError`.
That is useful for a demonstration, but in real code the right fix is to correct the recursion.

```java
int depth(int n) {
    return depth(n + 1) + 1;
}

try {
    depth(0);
} catch (Exception e) {
    System.out.println("Exception");
} catch (StackOverflowError e) {
    System.out.println("Error, message " + e.getMessage());
}
```
```output
Error, message null
```

### ClassNotFoundException and NoClassDefFoundError

`ClassNotFoundException` and `NoClassDefFoundError` sound alike but belong to different branches. A
`ClassNotFoundException` is a checked exception. Code that loads a class by its name, such as
`Class.forName("a.b.C")`, throws it when no such class exists. A `NoClassDefFoundError` is an `Error`. The JVM
throws it when a class that was present at compile time can't be loaded at run time, for example because a JAR file
is missing from the class path.

### Failures in static initializers

If the static initialization of a class ends with an exception, the JVM wraps it in an
`ExceptionInInitializerError`; the original exception is its cause. The class is then marked as unusable. Every
later attempt to use the class fails with a `NoClassDefFoundError`, although the class file exists. When a log
contains such a `NoClassDefFoundError` with the text "Could not initialize class", the full details of the real
reason are in the first error, earlier in the log.

```java
class Config {
    static int port = Integer.parseInt("80a");
}

for (int i = 0; i < 2; i++) {
    try {
        System.out.println(Config.port);
    } catch (LinkageError e) {
        System.out.println(e.getClass().getSimpleName());
    }
}
```
```output
ExceptionInInitializerError
NoClassDefFoundError
```

The wrapping in an `ExceptionInInitializerError` applies only to exceptions that are not already an `Error`. If a
static initializer throws an `Error`, for example a `StackOverflowError`, that error reaches the caller unchanged.

## 3. Checked and unchecked exceptions

### Which exceptions are checked

*Unchecked* exceptions are `RuntimeException`, `Error` and all their subclasses. Every other `Throwable` is
*checked*, including `Throwable` and `Exception` themselves. The difference exists only for the compiler. At run
time, checked and unchecked exceptions are thrown, propagated and caught in exactly the same way.

| Question | Checked | Unchecked |
|---|---|---|
| Base classes | `Exception` (without `RuntimeException`), `Throwable` | `RuntimeException`, `Error` |
| Must be caught or declared | Yes, the compiler demands it | No |
| Typical reason | A problem outside the program | A programming mistake |
| Examples | `IOException`, `InterruptedException`, `ClassNotFoundException` | `NullPointerException`, `IllegalStateException` |

The rule for checked exceptions is called *catch or declare*. If the body of a method can throw a checked
exception, the method either handles it with `catch` or lists the exception, or one of its superclasses, in a
`throws` clause. Otherwise the compiler reports "unreported exception ...; must be caught or declared to be
thrown". The following method doesn't compile, because `Files.readString` declares `IOException`.

```java error
String load(Path file) {
    return Files.readString(file);
}
```

### The compiler looks at declarations, not at behaviour

The compiler decides from the declared `throws` clauses which checked exceptions are possible. It doesn't analyse
whether a call can really fail. A `StringReader` reads from a text in memory, but its method `read` declares
`IOException`, so the caller must deal with that exception even though it can't be caused by a disk or a network.

The reverse check exists too. A `catch` clause for a checked exception that the `try` block can never throw is a
compile error: "exception IOException is never thrown in body of corresponding try statement". The following code
doesn't compile for this reason.

```java error
try {
    int sum = 1 + 2;
} catch (IOException e) {
    System.out.println("can't happen");
}
```

Catch clauses for `Exception` and `Throwable` are exempt from this check, because these two types also cover
unchecked exceptions, which can occur anywhere. Clauses for unchecked types such as `NullPointerException` are
always allowed as well.

### Fields and initializers

A static field or a static initializer block can't throw a checked exception out of the class, because there is no
method that could declare it. The exception has to be caught inside a static block or a method and is usually
wrapped in an unchecked one. An instance field may use an expression that throws a checked exception, but only if
every constructor of the class declares this exception and at least one constructor is written explicitly.

```java compile
class Settings {
    private final String text = Files.readString(Path.of("settings.txt"));

    Settings() throws IOException {
    }
}
```

The class `Settings` compiles because its only constructor declares `IOException`. Without the constructor, the
same field would be a compile error, because the default constructor that the compiler adds has no `throws` clause.

### Choosing between checked and unchecked

A checked exception is reasonable when the caller can do something useful about the problem, for example ask for
another file name. An unchecked exception fits when the problem is a mistake in the calling code, or when no caller
nearby can recover. Many libraries use only unchecked exceptions, because checked ones spread through all method
signatures and can't pass through interfaces such as `Runnable`, whose `run` method declares no exceptions.

> Common mistake: Declaring a new exception as a direct subclass of `Throwable`. Such an exception is checked and
> is not caught by `catch (Exception e)`, which surprises nearly every caller. Extend `Exception` or
> `RuntimeException`.

## 4. Common runtime exceptions and their causes

### Overview

| Exception | Typical cause |
|---|---|
| `NullPointerException` | Calling a method or reading a field on `null`, unboxing `null` |
| `ArrayIndexOutOfBoundsException` | An array index below 0 or not smaller than the length |
| `ArithmeticException` | Integer division or remainder by zero |
| `ClassCastException` | Casting an object to a type it doesn't have |
| `NumberFormatException` | Parsing a text that is not a valid number |
| `UnsupportedOperationException` | Changing an unmodifiable collection |
| `NoSuchElementException` | Asking an empty source for an element, for example `iterator.next()` |
| `ArrayStoreException` | Storing an object of the wrong type in an array |
| `NegativeArraySizeException` | Creating an array with a negative length |

### Family relationships

Some runtime exceptions are subclasses of others, and a `catch` clause for the parent also handles the child.
`NumberFormatException` is a subclass of `IllegalArgumentException`. `ArrayIndexOutOfBoundsException` and
`StringIndexOutOfBoundsException` are subclasses of `IndexOutOfBoundsException`. `InputMismatchException`, thrown
by `Scanner.nextInt` for a token that is not a number, is a subclass of `NoSuchElementException`.

```java
try {
    Integer.parseInt("3.5");
} catch (IllegalArgumentException e) {
    System.out.println(e);
}
```
```output
java.lang.NumberFormatException: For input string: "3.5"
```

### Arithmetic

Integer division by zero throws an `ArithmeticException` with the message "/ by zero", and so does the remainder
operator `%`. Division of `double` or `float` values never throws: `1.0 / 0` is `Infinity`, and `0.0 / 0` is `NaN`.
The exact methods `Math.addExact` and `Math.toIntExact` also throw an `ArithmeticException`, but for an overflow.
`BigDecimal.divide` throws it when the exact result has endless decimal places and no rounding was given.

### Casts and arrays

A `ClassCastException` appears when a cast compiles but the object has a different class at run time. The compiler
rejects casts that can never work, for example from `Integer` to `String`, so the exception occurs mostly after a
value was stored as `Object` or in another general type. Casting `null` never throws: the result is simply `null`.

An `ArrayStoreException` is possible because a `String[]` can be assigned to a variable of the type `Object[]`. The
array still remembers that it was created for strings. Storing an `Integer` through the `Object[]` variable
compiles, but it throws at run time, as this example does:

```java throws
Object[] values = new String[2];
values[0] = "text";
values[1] = 42;
```

### Different exceptions for "nothing there"

Several methods report a missing element in different ways, and mixing them up leads to the wrong `catch` clause.
`ArrayList.get(0)` on an empty list throws an `IndexOutOfBoundsException`. `ArrayList.getFirst()` and
`iterator().next()` throw a `NoSuchElementException`. `Optional.get()` on an empty `Optional` also throws a
`NoSuchElementException`, with the message "No value present". `Map.get` throws nothing and returns `null` for an
unknown key.

`Enum.valueOf`, for example `DayOfWeek.valueOf("FUNDAY")`, throws an `IllegalArgumentException` for an unknown
name, and a `NullPointerException` if the name is `null`. It never returns `null`, so checking its result for
`null` is useless code.

### Illegal state of an object

An `IllegalStateException` says that the object is not in the right state for a call, although the arguments are
fine. Reading from a `Scanner` after `close()` throws it, and so does calling `remove()` on an iterator before the
first `next()`. Calling `start()` twice on the same `Thread` throws an `IllegalThreadStateException`, which,
despite its name, is a subclass of `IllegalArgumentException`.

## 5. throw and throws

### Two keywords with different jobs

`throw` is a statement inside a method body. It is followed by one expression, an exception object, and ends the
normal flow at once. `throws` is part of a method or constructor declaration. It is followed by a list of exception
types and only announces what may happen; it doesn't throw anything.

```java
void withdraw(int balance, int amount) throws IOException, TimeoutException {
    if (amount > balance) {
        throw new IllegalArgumentException("amount " + amount + " is above " + balance);
    }
    System.out.println("paid out " + amount);
}

withdraw(100, 30);
```
```output
paid out 30
```

The method `withdraw` compiles although its body never throws an `IOException` or a `TimeoutException`. A `throws`
clause may name checked exceptions that the body doesn't throw. This keeps the freedom to throw them later, and it
lets subclasses throw them. Every caller has to catch or declare the listed exceptions in any case.

### What can be thrown

The expression after `throw` must have the type `Throwable` or a subtype. `throw "failed"` doesn't compile, because
a `String` is not a `Throwable`. The object is normally created in the same statement with `new`, but it can also
be a variable or the result of a method call. `throw null` compiles, but at run time it throws a
`NullPointerException`.

A statement directly after `throw` in the same block can never run, and the compiler rejects it with "unreachable
statement". The following method doesn't compile, because of the call to `println`.

```java error
void fail() {
    throw new IllegalStateException("closed");
    System.out.println("after");
}
```

The compiler also knows that a method can't end normally after a `throw`. A method with a return type therefore
needs no `return` statement on a path that ends with `throw`. A method that always throws can even have a return
type such as `int` and no `return` statement at all.

### Unchecked exceptions in a throws clause

An unchecked exception may be listed in a `throws` clause, but this has no effect for the compiler: callers don't
need to catch it. The usual style is to leave unchecked exceptions out of the clause and to describe them with the
Javadoc tag `@throws`, together with the condition that causes them, for example "`@throws
IllegalArgumentException` if `size` is negative".

### Declaring precise types

A `throws` clause should name the exceptions as precisely as useful. With `throws Exception` a caller has to catch
`Exception` and can no longer see which problems are possible. `throws IOException` is already a good summary for
all file problems, because `FileNotFoundException` and `NoSuchFileException` are subclasses of `IOException`;
naming the subclasses in addition is allowed but changes nothing for the compiler.

> Common mistake: Adding `throws Exception` to a method just to make a compile error go away. The clause then
> spreads to all callers, because each of them must catch or declare `Exception` as well.

## 6. try, catch and multi-catch

### The first matching clause wins

A `try` statement can have several `catch` clauses. When an exception is thrown in the `try` block, Java checks the
clauses from top to bottom and runs the first one whose type is the class of the exception or a superclass of it.
At most one `catch` block runs. The others are skipped, even if they would match too.

```java
void read(String name) {
    try {
        if (name.isEmpty()) throw new FileNotFoundException("no name");
        throw new EOFException("empty file");
    } catch (FileNotFoundException e) {
        System.out.println("not found: " + e.getMessage());
    } catch (IOException e) {
        System.out.println("other I/O problem: " + e.getMessage());
    }
}

read("");
read("data.txt");
```
```output
not found: no name
other I/O problem: empty file
```

Because of the order, a clause for a subclass has to stand before a clause for its superclass. The other way round,
the second clause could never run, and the compiler reports "exception FileNotFoundException has already been
caught". This code doesn't compile:

```java error
try {
    new FileReader("data.txt").close();
} catch (IOException e) {
    System.out.println("I/O problem");
} catch (FileNotFoundException e) {
    System.out.println("not found");
}
```

### What a catch clause covers

A `catch` clause handles only exceptions from its own `try` block. An exception that is thrown inside a `catch`
block is not handled by the other clauses of the same `try` statement. It leaves the statement, and only an outer
`try` statement or a caller can catch it.

```java
try {
    try {
        throw new IllegalStateException("first");
    } catch (IllegalStateException e) {
        throw new IllegalArgumentException("second");
    } catch (IllegalArgumentException e) {
        System.out.println("inner " + e.getMessage());
    }
} catch (IllegalArgumentException e) {
    System.out.println("outer " + e.getMessage());
}
```
```output
outer second
```

### Scope of variables

A variable declared inside a `try` block is not visible in the `catch` and `finally` blocks, nor after the
statement. A value that is needed later must be declared before `try`. If it is then assigned only inside the `try`
block, the compiler reports "variable might not have been initialized" for a use after the statement, because the
assignment may have been skipped. The following code compiles, since the `catch` block assigns the variable too.

```java
int port;
try {
    port = Integer.parseInt("80x");
} catch (NumberFormatException e) {
    port = 8080;
}
System.out.println(port);
```
```output
8080
```

The variable `port` can't be `final` in this pattern. The compiler assumes that the `try` block may have assigned
the variable before the exception occurred, and reports "variable port might already have been assigned" for the
assignment in the `catch` block. Moving the whole `try` statement into a small method that returns the value avoids
the problem.

### Multi-catch

One `catch` clause can handle several unrelated exception types, separated by a vertical bar. This avoids copying
the same handling code. The compiler gives the parameter the closest common supertype of the alternatives, so only
methods of that type can be called on it without a cast.

```java
for (String text : new String[] {"7", "x", null}) {
    try {
        System.out.println(10 / Integer.parseInt(text.strip()));
    } catch (NumberFormatException | NullPointerException e) {
        System.out.println(e.getClass().getSimpleName());
    }
}
```
```output
1
NumberFormatException
NullPointerException
```

Two rules apply only to multi-catch. The alternatives must not be related by subclassing: `IOException |
FileNotFoundException` is a compile error, because the first type already includes the second. And the parameter is
implicitly `final`, so assigning a new value to `e` in the block doesn't compile. In a `catch` clause with a single
type, the parameter may be reassigned, although this is bad style.

### How large a try block should be

A `try` block should contain the statements that belong to one operation. If it is too long, the reader can't see
which statement the `catch` clause is meant for, and an unexpected `IllegalArgumentException` from another line is
handled by mistake. Code that must run only after success but should not be protected goes after the `try`
statement, for example after a `return` in the `catch` block.

## 7. The finally block

### When finally runs

A `finally` block runs whenever control leaves the `try` statement: after normal completion, after a caught
exception, after an exception that no clause catches, and after `return`, `break` or `continue` inside the `try` or
`catch` block. A `try` statement needs at least one `catch` clause, a `finally` block or a resource. A lone `try`
block doesn't compile.

```java
String test(String text) {
    try {
        Integer.parseInt(text);
        return "number";
    } catch (NumberFormatException e) {
        return "text";
    } finally {
        System.out.println("finally for " + text);
    }
}

System.out.println(test("5"));
System.out.println(test("five"));
```
```output
finally for 5
number
finally for five
text
```

In both calls of `test`, the `finally` block runs after the `return` statement has decided on the result, but
before the caller gets it. That is why the line of the `finally` block is printed first.

### When finally does not run

A `finally` block doesn't run if the JVM ends before control leaves the `try` block. This happens after
`System.exit(...)` or `Runtime.halt(...)`, after a crash of the JVM and when the operating system kills the
process. It also doesn't run while the `try` block is still busy, for example in an endless loop. A daemon thread
can be cut off in the middle of a `try` block when the JVM shuts down, so important cleanup should not depend on
it.

### The returned value is computed first

`return x` in a `try` block evaluates the expression `x` and remembers the result, then the `finally` block runs.
Changing the local variable in `finally` doesn't change the remembered value. If the variable refers to a mutable
object, however, the reference is what is remembered, and changes to the object itself are visible to the caller.

```java
int number() {
    int n = 1;
    try {
        return n;
    } finally {
        n = 99;
    }
}

StringBuilder text() {
    StringBuilder sb = new StringBuilder("try");
    try {
        return sb;
    } finally {
        sb.append("+finally");
    }
}

System.out.println(number() + " " + text());
```
```output
1 try+finally
```

### return and throw inside finally

A `return` statement inside a `finally` block replaces everything that happened before. It overrides the return
value of the `try` block, and it silently discards an exception that was on its way to the caller. The method below
returns 2, and the `IllegalStateException` disappears without a trace.

```java
int broken() {
    try {
        throw new IllegalStateException("lost");
    } finally {
        return 2;
    }
}

System.out.println(broken());
```
```output
2
```

The compiler accepts a `return` in `finally`, but with the option `-Xlint:finally` it warns that the "finally
clause cannot complete normally". `break` and `continue` that leave the `finally` block have the same effect: they
discard a pending exception.

An exception thrown inside a `finally` block also replaces the original one. If the `try` block fails with an
`IOException` and the `finally` block then fails with an `IllegalStateException`, the caller sees only the second
exception. The first one is not attached to it automatically, not even as a suppressed exception. This is the main
reason why cleanup with `finally` is harder to write correctly than try-with-resources.

```java
try {
    try {
        throw new IOException("disk full");
    } finally {
        throw new IllegalStateException("close failed");
    }
} catch (Exception e) {
    System.out.println(e.getMessage() + ", suppressed: " + e.getSuppressed().length);
}
```
```output
close failed, suppressed: 0
```

### Good uses of finally

A `finally` block is the right tool for cleanup that is not connected to a closeable object: releasing a lock,
resetting a flag, or stopping a time measurement. With a `Lock`, the call to `lock()` belongs before the `try`
block. If it stood inside and failed, the `finally` block would call `unlock()` for a lock that the thread doesn't
hold, and for a `ReentrantLock` this throws an `IllegalMonitorStateException`.

## 8. try-with-resources

### Closing resources automatically

A *resource* is an object that must be closed after use, such as a file, a socket or a database connection. The
try-with-resources statement declares resources in parentheses after `try` and closes them automatically when the
block ends, normally or with an exception. Every class that implements `java.lang.AutoCloseable` can be used. For a
resource of another type, for example a `String`, the code doesn't compile.

Several resources are separated by semicolons. They are opened from left to right and closed in the reverse order,
so a resource can safely use the one declared before it. The resources are closed **before** a `catch` or `finally`
block of the same statement runs, which this example shows:

```java
record Res(String name) implements AutoCloseable {
    public void close() {
        System.out.println("close " + name);
    }
}

try (Res a = new Res("A"); Res b = new Res("B")) {
    System.out.println("body");
    throw new IllegalStateException("failed");
} catch (IllegalStateException e) {
    System.out.println("catch " + e.getMessage());
} finally {
    System.out.println("finally");
}
```
```output
body
close B
close A
catch failed
finally
```

If creating the second resource fails, the body doesn't run, but the first resource is still closed. A resource
whose value is `null` is allowed: Java skips the call to `close()` and throws no `NullPointerException`.

### Rules for resource variables

A resource variable is implicitly `final`, so assigning a new value to it is a compile error. Since Java 9, an
existing variable can be listed as well, for example `try (reader)`, if it is `final` or effectively final. After
such a statement the variable is still visible, but the object is closed. A resource declared in the parentheses is
visible only in the `try` block, not in `catch` or `finally`.

### Suppressed exceptions

When both the body and a `close()` method throw, the exception of the body is the more important one.
Try-with-resources throws that primary exception and attaches the exception from `close()` to it as a *suppressed*
exception. The method `getSuppressed()` returns an array with all of them, which is empty, never `null`, if there
are none. If only `close()` throws, its exception is propagated like any other.

```java
class Broken implements AutoCloseable {
    public void close() throws IOException {
        throw new IOException("close failed");
    }
}

try (Broken b = new Broken()) {
    throw new IllegalStateException("body failed");
} catch (Exception e) {
    System.out.println(e.getMessage());
    System.out.println(e.getSuppressed()[0].getMessage());
}
```
```output
body failed
close failed
```

Code can also call `addSuppressed` itself, for example when several independent steps are cleaned up in a loop. An
exception can't suppress itself: `e.addSuppressed(e)` throws an `IllegalArgumentException`, and passing `null`
throws a `NullPointerException`.

### AutoCloseable compared with Closeable

| Point | `AutoCloseable` | `Closeable` |
|---|---|---|
| Package | `java.lang` | `java.io` |
| `close()` declares | `Exception` | `IOException` |
| Calling `close()` twice | May have side effects, but idempotent code is recommended | Second call must have no effect |
| Relation | Parent interface | Extends `AutoCloseable` |

An implementation of `AutoCloseable` may declare a more precise exception in `close()`, or none at all, and usually
should. If `close()` declares a checked exception, the `try` statement must catch it or the method must declare it,
even if the body is harmless. The compiler describes this as an "exception thrown from implicit call to close()".

> Common mistake: Creating a resource inside the body or as a nested argument without its own variable. In `try
> (Wrapper w = new Wrapper(new Res("inner")))` only `w` is closed automatically. If the constructor of `Wrapper`
> fails, nobody closes the inner object. A separate variable for each resource avoids this.

## 9. Stack traces

### Reading a stack trace

A stack trace lists the method calls that were active when the exception object was created. The first line shows
the exception type and message. The line below it is the place where the exception was created, and every further
line is the caller of the line above. The last line is the start of the thread, often `main`.

```text
java.lang.IllegalStateException: Cannot load the price list
    at shop.PriceService.load(PriceService.java:41)
    at shop.OrderService.create(OrderService.java:27)
    at shop.Main.main(Main.java:12)
Caused by: java.nio.file.NoSuchFileException: prices.csv
    ...
    at shop.PriceService.load(PriceService.java:38)
    ... 2 more
```

In this trace, `OrderService.create` called `PriceService.load`, which threw the `IllegalStateException` in line 41.
The part after "Caused by" describes the original problem: the file `prices.csv` doesn't exist. The last "Caused
by" in a trace is normally the root cause and the best place to start. Within it, the first line that belongs to
the application's own packages, here line 38 of `PriceService.java`, usually shows where to look.

The text "... 2 more" doesn't mean that information is lost. The last two frames of the cause are the same as the
last two frames of the enclosing exception, so they are not printed again. Suppressed exceptions appear in the
trace too, indented and marked with "Suppressed:".

### When the trace is recorded

A `Throwable` records the stack trace in its constructor, not when it is thrown. An exception object that is
created in one method and thrown in another therefore points to the wrong place. The method `fillInStackTrace()`
replaces the recorded trace by the current one. Catching an exception and throwing the same object again keeps the
original trace.

```java
Exception create() {
    return new Exception("made here");
}

void throwLater() throws Exception {
    throw create();
}

try {
    throwLater();
} catch (Exception e) {
    System.out.println(e.getStackTrace()[0].getMethodName());
    System.out.println(e.getStackTrace()[1].getMethodName());
}
```
```output
create
throwLater
```

### Working with traces in code

`e.printStackTrace()` writes the trace to the standard error stream `System.err`, not to `System.out`. The
overloads with a `PrintStream` or a `PrintWriter` write it somewhere else. `e.getStackTrace()` returns an array of
`StackTraceElement` objects with the class, method, file name and line number; index 0 is the most recent call. The
line number is known only if the class was compiled with line number information, which `javac` includes by
default.

HotSpot limits a recorded trace to 1024 frames by default (`-XX:MaxJavaStackTraceDepth`). The trace of a
`StackOverflowError` is therefore usually cut off and shows only the repeating calls, not the beginning of the
recursion.

## 10. Causes, chaining and translation between layers

### Keeping the cause

When a method catches an exception and throws a different one, it should pass the original as the *cause*. Many
exception classes have a constructor with the parameters `(String message, Throwable cause)`. The cause is
available through `getCause()`, and it appears as "Caused by" in the stack trace. An exception created without a
cause returns `null` from `getCause()`.

The constructor with only a cause, for example `new RuntimeException(cause)`, sets the message to
`cause.toString()`, that is, the class name and message of the cause. The constructor with only a message leaves
the cause open.

```java
Exception low = new IOException("disk full");
System.out.println(new RuntimeException(low).getMessage());
System.out.println(new RuntimeException("Saving failed", low).getMessage());
System.out.println(new RuntimeException("Saving failed").getCause());
```
```output
java.io.IOException: disk full
Saving failed
null
```

### initCause

Some exception classes, such as `NumberFormatException` and `FileNotFoundException`, have no constructor for a
cause. For them, `initCause(cause)` sets it after creation. The method works at most once, and not at all if a
constructor already set the cause, even to `null`: then it throws an `IllegalStateException`. Passing the exception
itself as its cause throws an `IllegalArgumentException`.

### Translating exceptions

A layer of an application should throw exceptions that fit its own level. A service that finds customers should not
expose an `SQLException`, because its callers would then depend on the database technology. The storage code
catches the low-level exception and throws one that speaks about customers. This is called *exception translation*.

```java
class CustomerLoadException extends RuntimeException {
    CustomerLoadException(int id, Throwable cause) {
        super("Cannot load customer " + id, cause);
    }
}

String loadCustomer(int id) {
    try {
        throw new IOException("connection reset");
    } catch (IOException e) {
        throw new CustomerLoadException(id, e);
    }
}

try {
    loadCustomer(17);
} catch (CustomerLoadException e) {
    System.out.println(e.getMessage() + " <- " + e.getCause().getMessage());
}
```
```output
Cannot load customer 17 <- connection reset
```

The new message adds what the lower layer didn't know, here the number of the customer. Copying only the text, as
in `new CustomerLoadException(id + e.getMessage())` without the cause, loses the type and the stack trace of the
original problem. Translation is not needed at every method: wrapping the same exception in five layers only makes
the trace longer.

### Finding a certain cause

The interesting exception may be several levels deep. A loop over `getCause()` until it returns `null` reaches the
root cause. Reflection adds such a level: when a method called through `Method.invoke` throws, the caller gets an
`InvocationTargetException`, and `getCause()` returns the exception of the method itself.

For an `IOException` that has to pass through code without a `throws` clause, the JDK offers a ready-made wrapper,
the unchecked `UncheckedIOException`. Its constructor accepts only an `IOException` as the cause, and its
`getCause()` has the return type `IOException`, so the original can be rethrown without a cast.

## 11. Custom exceptions

### Writing an exception class

A custom exception is a normal class that extends `Exception` (checked) or `RuntimeException` (unchecked). By
convention its name ends with `Exception`. Constructors are not inherited, so the class has to define each
constructor it wants to offer and call the matching one with `super(...)`. Offering a parameter for the cause is
important for chaining.

A custom exception is worth writing when callers need to catch exactly this problem or need data about it. Data
belongs in fields with getters, so that no caller has to cut values out of the message text.

```java
class InsufficientFundsException extends Exception {
    private final long missingCents;

    InsufficientFundsException(long missingCents) {
        super("Missing " + missingCents + " cents");
        this.missingCents = missingCents;
    }

    long missingCents() {
        return missingCents;
    }
}

try {
    throw new InsufficientFundsException(250);
} catch (InsufficientFundsException e) {
    System.out.println(e.getMessage() + ", as a number: " + e.missingCents());
}
```
```output
Missing 250 cents, as a number: 250
```

### Rules and good habits

- A generic class can't extend `Throwable`. `class MyException<T> extends Exception` doesn't compile.
- A record or an enum can't be an exception, because neither can extend another class.
- `Throwable` implements `Serializable`, so every exception class is serializable. With `-Xlint:serial` the
  compiler warns if `serialVersionUID` is missing.
- A common base class, for example `ShopException`, lets callers catch all problems of one library with a single
  clause.
- An existing type is better than a new one if it already says everything: use `IllegalArgumentException` for a
  wrong argument and not a new `WrongArgumentException`.

### Good messages

The message of an exception is written for developers and operators, not for end users. It should contain the
values that led to the problem, such as "Port 70000 is outside 1 to 65535", and not just "invalid port". Passwords,
tokens and personal data must not be in it, because messages end up in log files. Text for the user interface
should be created where the exception is handled, since only that code knows the language of the user.

### Exceptions without a stack trace

`Throwable`, `Exception`, `RuntimeException` and `Error` have a protected constructor with the four parameters
message, cause, `enableSuppression` and `writableStackTrace`. A subclass that passes `false` for the last one
records no stack trace, and `getStackTrace()` returns an empty array. This makes the exception cheap to create but
hard to locate, so it suits only special cases such as control signals inside a framework.

## 12. Rethrowing and overriding

### Rethrowing the same exception

A `catch` block can do something, such as counting the failure, and then pass the same exception on with `throw e`.
The exception keeps its type, its stack trace and its cause. The caller can't see from the exception that it was
caught in between.

### Precise rethrow

If the parameter of a `catch` clause is effectively final, the compiler knows more than its declared type. For
`throw e` it assumes only those checked exceptions that the `try` block can really throw. This is called *precise
rethrow* and exists since Java 7. The following method catches `Exception`, but it only has to declare
`IOException`.

```java
void copy(Reader in) throws IOException {
    try {
        System.out.println((char) in.read());
    } catch (Exception e) {
        System.out.println("copy failed");
        throw e;
    }
}

copy(new StringReader("abc"));
```
```output
a
```

Precise rethrow stops working as soon as the parameter is assigned. With `e = new Exception("copy", e);` before
`throw e`, the compiler treats `e` as a plain `Exception`, and the method `copy` no longer compiles with `throws
IOException`. The same is true for a copy in another variable: `Exception x = e; throw x;` has the declared type
`Exception`.

### Exceptions and overriding

A method that overrides another one may not declare new or broader checked exceptions than the original. It may
declare the same exceptions, subclasses of them, fewer, or none. Unchecked exceptions are not limited. The rule
protects callers that only know the type of the parent. The next example doesn't compile, because `Exception` is
broader than `IOException`.

```java error
class Source {
    void open() throws IOException { }
}

class NetSource extends Source {
    @Override
    void open() throws Exception { }
}
```

What a caller must handle depends on the type of the variable, not of the object. In the code below,
`FileSource.open` declares no exception. The call through the variable `f` needs no `try`, but the call through `s`
would need one, although both variables refer to the same object.

```java
class Source {
    void open() throws IOException { }
}

class FileSource extends Source {
    @Override
    void open() { System.out.println("open"); }
}

FileSource f = new FileSource();
f.open();
Source s = f;
try { s.open(); } catch (IOException e) { System.out.println("never"); }
```
```output
open
open
```

### Constructors

For constructors the rule goes in the other direction. A constructor always calls a constructor of the superclass,
so it must declare the checked exceptions of that constructor or broader ones. It can't catch them, because
`super(...)` can't stand inside a `try` block. If a superclass constructor declares `IOException`, a subclass
without any constructor doesn't compile either: "unreported exception IOException in default constructor".

If a constructor throws, `new` returns no reference, so the caller never gets the half-built object. Resources that
the constructor already opened are not closed automatically. The constructor has to close them itself before it
lets the exception go.

## 13. Validating arguments and state

### Fail fast

*Fail fast* means checking arguments at the start of a method, before anything has been changed. The exception then
points to the caller who passed the wrong value. Without the check, a wrong `null` may be stored in a field and
cause a `NullPointerException` much later, in code that has nothing to do with the mistake.

### IllegalArgumentException or IllegalStateException

| Situation | Usual exception |
|---|---|
| An argument has a value that is never allowed | `IllegalArgumentException` |
| An argument is `null` although it must not be | `NullPointerException` |
| An index is outside the valid range | `IndexOutOfBoundsException` |
| The arguments are fine, but the object can't do this now | `IllegalStateException` |
| The object never supports this operation | `UnsupportedOperationException` |

A simple test helps to choose: if the call could succeed later with the same arguments, the state of the object is
the problem, and an `IllegalStateException` fits. If the call can never succeed with these arguments, it is an
`IllegalArgumentException`. In the example, a negative amount is always wrong, but paying into a closed account
depends on the state.

```java
class Account {
    private boolean closed;
    private int balance;

    void close() { closed = true; }

    void pay(int amount) {
        if (amount <= 0) throw new IllegalArgumentException("amount: " + amount);
        if (closed) throw new IllegalStateException("account is closed");
        balance += amount;
    }
}

Account account = new Account();
account.close();
for (int amount : new int[] {-5, 5}) {
    try {
        account.pay(amount);
    } catch (RuntimeException e) {
        System.out.println(e);
    }
}
```
```output
java.lang.IllegalArgumentException: amount: -5
java.lang.IllegalStateException: account is closed
```

### Helpers in java.util.Objects

`Objects.requireNonNull(value, "name")` returns the value if it is not `null` and otherwise throws a
`NullPointerException` with the given message, not an `IllegalArgumentException`. Because it returns its argument,
it fits into an assignment such as `this.name = Objects.requireNonNull(name, "name")`. An overload takes a
`Supplier<String>`, which creates the message only when it is needed.

`Objects.requireNonNullElse(value, fallback)` returns the fallback for `null` and throws a `NullPointerException`
only if both are `null`. `Objects.checkIndex(index, length)` returns the index if it is at least 0 and smaller than
the length, and otherwise throws an `IndexOutOfBoundsException`.

### Helpful NullPointerException messages

Since Java 14, the JVM can describe exactly what was `null`, and since Java 15 this is switched on by default. The
message names the operation that failed and the expression that was `null`. This helps with chains such as
`order.customer.name.length()`, where the line number alone doesn't show which part was missing.

```java
class Customer { String name; }
class Order { Customer customer = new Customer(); }

try {
    new Order().customer.name.length();
} catch (NullPointerException e) {
    System.out.println(e.getMessage());
}
```
```output
Cannot invoke "String.length()" because "customer.name" is null
```

The helpful text is computed only for exceptions that the JVM itself throws. A `NullPointerException` created with
`new` in Java code, also inside `Objects.requireNonNull(value)`, has the message `null` if no text was given. Names
of local variables appear only if the class was compiled with `javac -g`; otherwise the message contains a
placeholder such as `"<local4>"`.

## 14. Assertions, uncaught exceptions, cost and logging

### The assert statement

`assert condition : detail;` throws an `AssertionError` if the condition is `false`. Assertions are **disabled by
default**; then neither the condition nor the detail is evaluated. The option `java -ea` (`-enableassertions`)
switches them on for application classes, and `-ea:shop...` only for the package `shop` and its subpackages. The
next example prints 0, because the program was started without `-ea` and the increment in the condition never ran.

```java
int count = 0;
assert ++count > 0 : "count is " + count;
System.out.println(count);
```
```output
0
```

Assertions document things the programmer believes to be always true inside the code. They are wrong for checking
arguments of public methods or user input, because these checks would vanish in production. The condition must not
have side effects that the program needs. An `AssertionError` is an `Error`, so `catch (Exception e)` doesn't catch
it.

### Uncaught exceptions

An exception that no method catches ends its thread, not the whole program. By default, the message "Exception in
thread" with the thread name and the stack trace goes to `System.err`. The JVM continues as long as another
non-daemon thread runs. If the main thread dies from an exception, the `java` command returns exit code 1 after all
other non-daemon threads have ended.

A `Thread.UncaughtExceptionHandler` can replace the default output, for example to write to a log. A handler set
with `thread.setUncaughtExceptionHandler` has priority over the general one from the static method
`Thread.setDefaultUncaughtExceptionHandler`. A handler is called when the thread is already ending: it can report
the exception but can't bring the thread back.

```java
Thread worker = new Thread(() -> {
    throw new IllegalStateException("no data");
}, "worker-1");
worker.setUncaughtExceptionHandler((thread, e) ->
        System.out.println(thread.getName() + " died: " + e.getMessage()));
worker.start();
worker.join();
System.out.println("main goes on");
```
```output
worker-1 died: no data
main goes on
```

### Anti-patterns

- **Empty catch block.** The problem disappears, and the program continues with wrong data. If ignoring is really
  right, a comment should say why.
- **Broad catch clauses everywhere.** Catching `Throwable` or `Exception` also hides programming mistakes such as a
  `NullPointerException`. A broad clause belongs only at a boundary, for example in the main loop of a server.
- **Log and rethrow.** Every layer that logs and throws again writes the same stack trace once more. An exception
  should be either handled, which includes logging it, or passed on.
- **Exceptions for normal flow.** Ending a loop over an array by catching an `ArrayIndexOutOfBoundsException` is
  slower and harder to read than a normal condition.
- **Swallowing an interruption.** Code that catches an `InterruptedException` and can't throw it on should call
  `Thread.currentThread().interrupt()`, so that the interruption is not lost.

### What exceptions cost

A `try` block costs practically nothing in HotSpot as long as no exception occurs, because the compiler stores the
handlers in a separate exception table of the method. Creating an exception is the expensive part: the constructor
walks through the whole call stack to record it, so deep stacks cost more.

HotSpot has a related optimization that confuses many people. If the same implicit exception, such as a
`NullPointerException`, occurs very often in compiled code, the JVM may throw a preallocated exception without a
stack trace and message. The full trace is then in the older part of the log. The option
`-XX:-OmitStackTraceInFastThrow` switches this off.

### Logging exceptions

A log entry needs the complete exception, not only `e.getMessage()`, which can be `null` and has neither type nor
location. With `java.util.logging` the exception is passed as the last argument: `logger.log(Level.SEVERE, "Import
failed", e)`. Other logging libraries work in a similar way. Joining it to the text, as in `"Import failed " + e`,
only adds the result of `toString()`, so the stack trace and all causes are missing. `e.printStackTrace()` bypasses
the logging system with its levels, files and formats, and should not stay in production code.
