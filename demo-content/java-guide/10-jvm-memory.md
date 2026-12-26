---
title: The JVM, Memory and Garbage Collection
pdf: Java Guide - 10 JVM and Memory.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# The JVM, Memory and Garbage Collection

This chapter explains what happens below the Java language: how classes are compiled, loaded and turned into machine
code, where the JVM keeps its data, how garbage collectors find and remove unused objects, and how to examine and
configure a running program. Statements about flags and default values describe HotSpot, the JVM of OpenJDK, in Java 21.

**In this chapter:**

- JDK, JRE, JVM and bytecode
- Loading, linking and initializing classes
- Interpreter and JIT compiler
- Memory areas of the JVM
- How objects are stored
- Reachability and garbage
- Generational garbage collection
- The garbage collectors of Java 21
- Heap settings and containers
- StackOverflowError and OutOfMemoryError
- Memory leaks
- Soft, weak and phantom references, Cleaner
- Tools for a running JVM

## 1. JDK, JRE, JVM and bytecode

### Three names

The **JVM** (Java Virtual Machine) is the program that runs bytecode. It loads classes, manages memory and compiles hot
code to machine code. The **JRE** (Java Runtime Environment) is a JVM together with the class library, enough to run
programs but not to compile them. The **JDK** (Java Development Kit) contains all of this and the development tools, such
as `javac`, `jar`, `javap`, `jcmd` and `jshell`.

Since Java 11 Oracle and the OpenJDK project no longer offer a separate JRE download. Some other vendors still build one.
A program can also bring its own small runtime: the tool `jlink` creates a runtime image that contains only the modules
the program needs.

The JVM is defined by a specification, and there are several implementations. **HotSpot** is the one in OpenJDK and in
most distributions. Eclipse OpenJ9 is another. The specification says for example that a heap exists and that it is
managed automatically, but it does not demand a particular garbage collector or generations.

### From source to bytecode

`javac` translates source files into **class files** with **bytecode**, the instructions of the JVM. Every class, also
each nested, local and anonymous one, gets its own class file: a class `Outer` with a nested class `Inner` produces
`Outer.class` and `Outer$Inner.class`. Bytecode does not depend on the operating system or the processor, so the same
class file runs on Windows and Linux. The JVM itself is different for each platform.

The JVM is a **stack machine**. Instructions take their operands from an operand stack and put the result back. The
command `javap -c` shows the bytecode of a class. For the method `static int add(int a, int b) { return a + b; }` it
prints four instructions: two load the parameters, `iadd` adds them, and `ireturn` returns the result.

```text
static int add(int, int);
  Code:
     0: iload_0
     1: iload_1
     2: iadd
     3: ireturn
```

Five instructions call methods. `invokestatic` calls static methods, `invokevirtual` calls normal instance methods, and
`invokeinterface` calls methods through an interface. `invokespecial` calls constructors and `super` methods.
`invokedynamic` lets a bootstrap method decide at run time what is linked to the call; `javac` uses it for lambdas and,
since Java 9, for the concatenation of strings.

A small program does not need a separate compile step. Since Java 11 `java Main.java` compiles a single source file in
memory and runs it. No class file is written to the disk.

### Class file versions

Every class file starts with the four bytes `CAFEBABE` in hexadecimal notation, followed by the minor and the major
version. Each Java version has its own major version. The numbers go up by one per release, so the major version is the
Java version plus 44.

| Java version | Major version of the class file |
|---|---|
| 8 | 52 |
| 11 | 55 |
| 17 | 61 |
| 21 | 65 |

The next example reads the first bytes of its own class `Point`, which was compiled for Java 21. It prints the magic
number and the major version 65.

```java
record Point(int x, int y) { }
try (var in = new DataInputStream(Point.class.getResourceAsStream("Point.class"))) {
    System.out.println(Integer.toHexString(in.readInt()));
    int minor = in.readUnsignedShort();
    System.out.println(minor + " " + in.readUnsignedShort());
}
```
```output
cafebabe
0 65
```

A JVM runs class files of its own version and of older versions. A newer class file is rejected with an
`UnsupportedClassVersionError`. The message contains both numbers, for example "class file version 65.0, this version of
the Java Runtime only recognizes class file versions up to 61.0": the class was compiled for Java 21 and started with
Java 17.

`javac --release 17` creates class files for Java 17 and also allows only the class library of Java 17. The older pair
`-source 17 -target 17` sets the language level and the class file version, but it does not check the library. A program
compiled this way with JDK 21 can call `List.getFirst()`, a method of Java 21, and fail on Java 17 with a
`NoSuchMethodError`.

## 2. Loading, linking and initializing classes

### Three phases

The JVM brings a class into the program in three phases. Most classes are loaded lazily, when they are needed for the
first time and not at the start of the program.

1. **Loading** finds the bytes of the class file and creates the `Class` object.
2. **Linking** verifies the bytecode, creates the static fields with their default values (preparation), and replaces
   symbolic references by direct ones (resolution). A JVM may resolve a reference only when it is used.
3. **Initialization** runs the static initializers and the assignments of static fields, in the order of the source text.

**Verification** checks that the bytecode is valid and safe, for example that no instruction uses an `int` as a
reference. It protects the JVM from damaged or manipulated class files. A failure causes a `VerifyError`.

### When a class is initialized

A class is initialized at its first **active use**. Active uses are creating an instance, calling a static method,
reading or writing a static field that is not a constant, and `Class.forName(name)`. The superclass is initialized before
the subclass. Initialization happens only once per class and class loader, and the JVM makes sure that only one thread
does it.

Some uses look like active uses but don't initialize a class: reading a compile-time constant, creating an array of the
type, and using the literal `Config.class`. In the example `Config.MAX` is a constant that the compiler copied into the
calling class, so nothing is initialized. `Config.name` is a normal static field, and reading it runs the static block
first.

```java
class Config {
    static final int MAX = 5;
    static String name = "demo";
    static { System.out.println("init"); }
}
System.out.println(Config.MAX);
Config[] array = new Config[3];
System.out.println("array created");
System.out.println(Config.name);
```
```output
5
array created
init
demo
```

Because constants are copied, a changed constant has an effect only when all classes that use it are compiled again. If a
library changes `static final int MAX = 5` to 10 and only the library is replaced, the old program still uses 5.

A static field belongs to the class that declares it. Reading an inherited static field through a subclass initializes
only the superclass, as the first line of this example shows. Creating an object of the subclass then initializes the
subclass too. The block of `Base` does not run a second time.

```java
class Base {
    static int count = 1;
    static { System.out.println("Base"); }
}
class Derived extends Base {
    static { System.out.println("Derived"); }
}
System.out.println(Derived.count);
new Derived();
```
```output
Base
1
Derived
```

An exception in a static initializer leads to an `ExceptionInInitializerError` with the original exception as its cause.
The class is then marked as failed. Every later use throws a `NoClassDefFoundError` with a message that starts with
"Could not initialize class". In the example the first access shows the first error and the second access the other one.

```java
class Broken {
    static int value = Integer.parseInt("x");
}
for (int i = 0; i < 2; i++) {
    try {
        System.out.println(Broken.value);
    } catch (LinkageError e) {
        System.out.println(e.getClass().getSimpleName());
    }
}
```
```output
ExceptionInInitializerError
NoClassDefFoundError
```

### Class loaders

A **class loader** finds and loads classes. Java has three built-in ones:

| Class loader | What it loads |
|---|---|
| Bootstrap | core classes such as `java.lang.String`; it is part of the JVM |
| Platform | other modules of the JDK, for example `java.sql` |
| Application (system) | the classes on the class path and module path of the program |

`getClassLoader()` returns `null` for a class of the bootstrap loader, because this loader is not a Java object. The
example prints the loader of `String`, then the name of the loader of the program itself and of its parent. The
extension class loader of Java 8 was replaced by the platform class loader in Java 9.

```java
class App { }
System.out.println(String.class.getClassLoader());
ClassLoader loader = App.class.getClassLoader();
System.out.println(loader.getName() + ", parent " + loader.getParent().getName());
```
```output
null
app, parent platform
```

The built-in loaders work with **parent delegation**: a loader asks its parent first and searches itself only if the
parent does not find the class. For this reason a class named `java.lang.String` on the class path never replaces the
real one. Application servers and plug-in systems use own class loaders, which sometimes change this order.

A class is identified by its name **and** its class loader. If two loaders load the same class file, the JVM sees two
different classes. A cast between them fails with a `ClassCastException`, whose message confusingly names the same class
twice, together with the two loaders.

### ClassNotFoundException and NoClassDefFoundError

`ClassNotFoundException` is a checked exception. It appears when code asks for a class **by name**, for example with
`Class.forName("com.example.Driver")`, and the class is not on the class path. `NoClassDefFoundError` is an `Error`. It
appears when a class was there at compile time but the JVM cannot find it, or could not initialize it, at run time. A
typical cause is a missing JAR file.

`Class.forName(name)` loads **and initializes** a class. `loader.loadClass(name)` only loads it, so its static block does
not run at this point. In the example the block of `Driver` runs only in the second call, after "loaded" was printed.

```java
class Driver {
    static { System.out.println("static block"); }
}
ClassLoader loader = ClassLoader.getSystemClassLoader();
loader.loadClass("Driver");
System.out.println("loaded");
Class.forName("Driver");
```
```output
loaded
static block
```

### Class data sharing

**Class data sharing** (CDS) shortens the start of a JVM. Loaded and prepared classes are stored in an archive file, and
later JVMs map this file into memory and don't parse the classes again. Several JVMs on one computer can share the
read-only part. Since Java 12 the JDK contains an archive for its own core classes, and it is used by default.

An archive can also contain the classes of an application (AppCDS). `java -XX:ArchiveClassesAtExit=app.jsa -jar app.jar`
writes it when the program ends, and `java -XX:SharedArchiveFile=app.jsa -jar app.jar` uses it. Since Java 19 the option
`-XX:+AutoCreateSharedArchive` together with `-XX:SharedArchiveFile` creates and renews the file automatically. Only
classes from JAR files are archived, not classes from directories. CDS stores class data and no compiled machine code.

## 3. Interpreter and JIT compiler

### Interpreting and compiling

HotSpot starts to execute a method with the **interpreter**, which works through the bytecode one instruction at a time.
It counts how often a method is called and how often its loops run. Methods that are used often are called hot, and the
**JIT compiler** (just in time) translates them to machine code in background threads while the program runs. The
machine code is kept in memory only and is lost when the JVM ends.

HotSpot has two JIT compilers. **C1** compiles quickly and produces reasonable code. **C2** needs much more time and
produces highly optimized code, for which it uses data that was collected while the program ran. **Tiered compilation**
combines them and is the default. It has five levels:

| Level | Meaning |
|---|---|
| 0 | interpreter |
| 1 | C1, full optimization of C1, no profile |
| 2 | C1 with a small profile (counters only) |
| 3 | C1 with a full profile |
| 4 | C2 |

A typical hot method goes from level 0 to 3 and then to 4. In Java 21 a method becomes a candidate for level 3 after
about 200 calls and for level 4 after about 5,000 calls; loop iterations count as well, and the limits rise when the
compiler queue is long. A very simple method such as a getter ends at level 1, because C2 could not improve it.

**On-stack replacement** (OSR) helps methods with a long loop that are called only once. The JVM compiles the method
while the loop is running and switches to the machine code in the middle of the loop. Without OSR a `main` method with a
long loop would stay in the interpreter to the end.

### Optimizations and deoptimization

The most important optimization is **inlining**: the body of a called method replaces the call. It removes the cost of the
call and makes further optimizations possible. By default C2 inlines small methods of up to 35 bytes of bytecode even if
the call is not very frequent, and hot methods of up to 325 bytes. Code that is split into small methods is therefore
usually not slower than one large method.

**Escape analysis** finds objects that are never visible outside a method and the methods inlined into it. C2 can then
omit the object and keep its fields in registers, which is called **scalar replacement**. It can also remove locks on
such objects. HotSpot does not put complete objects on the stack; it replaces them by their fields.

C2 makes assumptions from the collected data, for example that an interface call always reaches the same class. If a newly
loaded class makes the assumption wrong, the JVM throws the machine code away and continues in the interpreter. This is
called **deoptimization**. Later the method can be compiled again.

### Warm-up and measuring

A Java program is slower during its first seconds because classes are loaded and code still runs in the interpreter. This
phase is called **warm-up**. A simple measurement with `System.nanoTime()` around one call therefore says little. The
compiler may even remove a calculation completely if its result is never used. The tool JMH (Java Microbenchmark
Harness) runs warm-up rounds first and prevents such errors.

Some flags help to understand the compiler. `-Xint` uses only the interpreter and makes most programs many times slower.
`-Xcomp` compiles methods at their first call, which makes the start slow. `-XX:+PrintCompilation` prints a line for each
compiled method, and `-XX:TieredStopAtLevel=1` switches C2 off, which can help short-lived programs.

## 4. Memory areas of the JVM

### Overview

| Area | Content | Per thread? | Important flag |
|---|---|---|---|
| Heap | objects and arrays | shared | `-Xms`, `-Xmx` |
| Stack | frames with local variables and operands | one per thread | `-Xss` |
| Metaspace | data of loaded classes | shared | `-XX:MaxMetaspaceSize` |
| Code cache | machine code of the JIT compiler | shared | `-XX:ReservedCodeCacheSize` |
| Direct memory | content of direct byte buffers | shared | `-XX:MaxDirectMemorySize` |

`-Xmx` limits only the **heap**. The process needs more memory than that: stacks, metaspace, code cache, direct buffers
and the data of the garbage collector are outside the heap. A JVM with `-Xmx1g` can easily use 1.3 GB or more.

### Stack and heap

Each platform thread has its own **stack**. Every method call adds a **frame** with the parameters, the local variables
and the operand stack of the method, and the frame disappears when the method returns or throws. A local variable of a
primitive type holds its value in the frame. A local variable of a reference type holds only the reference, and the
object is on the heap.

Fields always belong to their object, so an `int` field is on the heap together with it. The sentence "primitives are on
the stack" is true only for local variables. An `int[]` is an object, so its elements are on the heap as well.

The heap is shared by all threads, and allocation there is still cheap. Each thread gets a small private part of the
young generation, a **thread-local allocation buffer** (TLAB). Creating a normal object mostly means moving a pointer in
this buffer, without a lock.

The size of a platform thread stack is 1 MB by default on 64-bit Linux and is set with `-Xss`, for example `-Xss512k`.
The operating system reserves this address range, but it provides real memory only for pages that are used. The stack of
a virtual thread is stored in the heap while the thread is not running.

### Metaspace

**Metaspace** holds the data of loaded classes: their structure, the bytecode of the methods and the constant pools. It
uses native memory and replaced the permanent generation (PermGen) in Java 8. By default no maximum is set for metaspace
as a whole. The old option `-XX:MaxPermSize` is not accepted by Java 21.

Metaspace of a class is released only when its **class loader** can be garbage collected, and with it all classes of the
loader. The classes of the application class loader therefore stay until the end of the program. Static fields are not in
metaspace: HotSpot stores them on the heap, in the `Class` object. The string pool is also on the heap, since Java 7.

### Code cache and direct memory

The **code cache** holds the machine code of the JIT compilers. Its default maximum is 240 MB with tiered compilation.
When it is full, HotSpot prints a warning and may stop compiling, and then the program becomes slow without any error.

**Direct memory** is native memory for `ByteBuffer.allocateDirect(n)`. Input and output with a direct buffer avoids a copy
between the heap and native memory. Its limit is by default as large as the maximum heap size. The memory is released
only after the small buffer object on the heap has been garbage collected. A buffer from `ByteBuffer.allocate(n)` is
different: its content is a normal `byte[]` on the heap.

`Runtime` gives a program some numbers about its own heap. `maxMemory()` is the upper limit (about `-Xmx`),
`totalMemory()` is the size that is reserved from the operating system at the moment, and `freeMemory()` is the unused
part of `totalMemory()`. The used heap is `totalMemory() - freeMemory()`. The example checks the order of the values,
which holds in every run.

```java
Runtime rt = Runtime.getRuntime();
long used = rt.totalMemory() - rt.freeMemory();
System.out.println(used > 0 && used <= rt.totalMemory());
System.out.println(rt.totalMemory() <= rt.maxMemory());
```
```output
true
true
```

> Common mistake: reading `freeMemory()` as the memory that is still available to the program. The heap can still grow up
> to `maxMemory()`, so the available memory is `maxMemory() - used`.

## 5. How objects are stored

### Header, fields and padding

The specification does not say how an object looks in memory. On 64-bit HotSpot with default settings every object starts
with a **header** of 12 bytes: 8 bytes called the mark word, for example for the identity hash code, lock data and the
age of the object, and 4 bytes that point to the class. The fields follow, and the size is rounded up to a multiple of 8
bytes. An array has 4 more bytes for its length.

| Object | Calculation | Size |
|---|---|---|
| `new Object()` | 12, rounded up | 16 bytes |
| `Integer` | 12 + 4 | 16 bytes |
| `Long` | 12 + 8, rounded up | 24 bytes |
| object with one `boolean` | 12 + 1, rounded up | 16 bytes |
| object with two `int` fields | 12 + 8, rounded up | 24 bytes |
| `new int[0]` | 16 | 16 bytes |
| `new byte[10]` | 16 + 10, rounded up | 32 bytes |

An `Integer` needs 16 bytes for a value of 4 bytes, plus 4 bytes for each reference to it. An `int[]` with a million
elements takes about 4 MB, while an `Integer[]` with a million different values takes about 20 MB. A `boolean[]` uses one
byte per element, and a `BitSet` uses one bit.

HotSpot may change the order of fields to save space. A class with a `byte` and a `long` field does not need 7 empty bytes
between them. The order of declaration has no effect on the program, so sorting fields by hand saves nothing.

### Compressed references

On a 64-bit JVM a reference would need 8 bytes. HotSpot stores references on the heap in 4 bytes with **compressed oops**
(oop stands for ordinary object pointer). Because all objects start at a multiple of 8, the JVM can shift the 32-bit value
by 3 bits and so reach 32 GB. The option `-XX:+UseCompressedOops` is on by default if the maximum heap is smaller than
about 32 GB.

With `-Xmx32g` compressed references are switched off, and with `-Xmx31g` they are on. A program with a 33 GB heap can
therefore hold fewer objects than one with 31 GB, because every reference becomes twice as large. Heap sizes slightly
above 32 GB should be avoided. ZGC never uses compressed oops, whatever the heap size is.

### Identity hash code

`System.identityHashCode(obj)` returns the hash code that `Object.hashCode()` would give, even if the class overrides
`hashCode()`. It is not the address of the object. HotSpot creates the number at the first request and stores it in the
header, so it stays the same when the garbage collector moves the object. Two different objects can have the same identity
hash code. In the example the identity hash code does not change during a collection.

```java
Object o = new Object();
int before = System.identityHashCode(o);
System.gc();
System.out.println(before == System.identityHashCode(o));
System.out.println(before == o.hashCode());
```
```output
true
true
```

## 6. Reachability and garbage

### GC roots

A garbage collector does not search for garbage. It searches for **live** objects and treats everything else as free
memory. It starts at the **GC roots** and follows all references. An object that can be reached this way is kept. The most
important roots are:

- local variables and parameters in the frames of all running methods
- static fields of loaded classes
- running threads
- references held by native code (JNI)

An object is **eligible** for garbage collection when no chain of strong references leads from a root to it. The collector
is not obliged to remove it at once, and it may never do so if the program ends before. Java has no command that frees a
single object, and setting a variable to `null` only removes one reference.

In the following code, two `Node` objects refer to each other. After both variables are `null`, no root leads to them, and
both can be removed, although each of them is still referenced by the other. Tracing collectors have no problem with such
cycles. A system that only counts references would never free them.

```java
class Node { Node other; }
Node a = new Node();
Node b = new Node();
a.other = b;
b.other = a;
a = null;      // both objects are still reachable through b
b = null;      // now both are eligible for garbage collection
```

A reference inside a collection keeps an object alive too. With `list.add(obj); obj = null;` the object stays reachable
through the list. Assigning `null` to local variables is rarely useful, because a variable is no longer a root as soon as
the method has ended, and compiled code may treat it as dead already after its last use.

### Asking for a collection

`System.gc()` is a request, and the specification does not guarantee any effect. HotSpot normally performs a full
collection, which can stop a program with a large heap for a noticeable time. Calls in production code are almost always
a mistake. The option `-XX:+DisableExplicitGC` makes the JVM ignore them. `Runtime.getRuntime().gc()` does the same as
`System.gc()`.

### Safepoints and stop-the-world

For some work the JVM has to stop all application threads. Such a pause is called **stop-the-world**. The threads stop at
**safepoints**, places in the code where the JVM knows where all references are. A thread that runs native code does not
have to stop, but it cannot return to Java code until the pause is over. All collectors of HotSpot that free memory have
at least short stop-the-world pauses; they differ in how much work they do outside of them.

## 7. Generational garbage collection

### Why generations

Most objects die young: a string for a log line or an iterator is needed for a moment only. This observation is called the
**weak generational hypothesis**. A generational collector divides the heap into a **young generation** for new objects
and an **old generation** for objects that lived longer. It collects the young generation often. This is cheap, because the
cost depends mainly on the objects that survive and not on the garbage.

In the Serial and Parallel collectors the young generation consists of **Eden** and two **survivor spaces**. New objects
are created in Eden, and one of the survivor spaces is always empty after a collection. G1 works in the same way with
groups of heap regions that have the roles Eden and survivor.

### A young collection step by step

1. Eden is full, and an allocation starts a young collection (minor GC).
2. Live objects from Eden and from the used survivor space are copied to the empty survivor space.
3. The **age** of these objects goes up by one.
4. Objects that have reached the age limit are copied to the old generation instead. This is called **promotion**.
5. Eden and the old survivor space are now completely free, and the two survivor spaces exchange their roles.

Copying has a useful side effect: the survivors lie next to each other, so the young generation has no gaps. A young
collection in HotSpot is a stop-the-world pause in Serial, Parallel and G1.

The highest possible age limit is 15, because the header has 4 bits for the age, and `-XX:MaxTenuringThreshold` is 15 by
default in Serial, Parallel and G1. HotSpot can promote earlier: if the objects of the lower ages fill a survivor space to
more than half, the limit is lowered. Objects that don't fit into the survivor space go directly to the old generation.
This **premature promotion** fills the old generation with short-lived objects.

### Sizes of the generations

With Serial and Parallel, `-XX:NewRatio=2` is the default: the old generation is twice as large as the young one, so the
young generation is one third of the heap. `-XX:SurvivorRatio=8` means that Eden is eight times as large as **one**
survivor space. For a fixed heap of 300 MB with the Serial collector this gives:

```text
heap 300 MB
  old generation    200 MB
  young generation  100 MB
    Eden             80 MB
    survivor space   10 MB
    survivor space   10 MB
```

G1 does not use a fixed ratio. It changes the size of the young generation from one collection to the next, between 5
and 60 percent of the heap, to reach its pause goal. Setting a fixed size with `-Xmn` with G1 takes away this freedom and
is not recommended.

### Minor, mixed and full collections

| Name | What is collected |
|---|---|
| Minor or young GC | the young generation only |
| Major or old GC | the old generation; the word is not used in the same way everywhere |
| Mixed GC (G1) | the young generation and some regions of the old one |
| Full GC | the whole heap, usually also unused classes in metaspace |

A young collection has to know which old objects refer to young ones, without searching the whole old generation. The JVM
marks changed parts of the old generation in a **card table** when a reference is written. The small piece of code that
does this at each write is called a **write barrier**.

The usual reasons for a full collection are an old generation without enough space for promoted objects, a call of
`System.gc()`, and metaspace that has reached its limit. Frequent full collections that free little memory show that the
heap is too small or that there is a memory leak.

## 8. The garbage collectors of Java 21

### Pause time and throughput

Two goals compete with each other. **Throughput** is the share of the time in which the program does its own work and not
garbage collection. **Pause time**, or latency, is how long the program stops at once. A nightly batch job needs
throughput, and a web server or a game needs short pauses. A third factor is **footprint**, the memory that is needed in
addition. No collector is the best in all three.

| Collector | Flag | Main property |
|---|---|---|
| Serial | `-XX:+UseSerialGC` | one GC thread, small footprint |
| Parallel | `-XX:+UseParallelGC` | several GC threads, highest throughput |
| G1 | `-XX:+UseG1GC` | balance, pause goal of 200 ms, the default |
| ZGC | `-XX:+UseZGC` | pauses normally below 1 ms, very large heaps |
| Shenandoah | `-XX:+UseShenandoahGC` | short pauses, not in all JDK builds |

Only one collector can be selected. Two of these flags at the same time end the start of the JVM with the message
"Multiple garbage collectors selected".

### Serial and Parallel

The **Serial** collector uses one thread for all its work and stops the program meanwhile. It is right for small heaps of
up to about 100 MB and for a single processor. The **Parallel** collector also stops the program for each collection, but
it uses several threads. It has the best throughput for batch jobs, but the pauses for a full collection grow with the
number of live objects and can last seconds on large heaps.

Both use copying in the young generation. In the old generation they mark the live objects and then **compact** them, which
means that they move them together so that no gaps remain.

### G1

**G1** (Garbage First) has been the default since Java 9. It divides the heap into **regions** of equal size, between 1 MB
and 32 MB, which the JVM chooses according to the heap size. Each region is Eden, survivor, old, humongous or free, and the
role can change. The parts of a generation don't lie next to each other in memory.

G1 tries to keep a **pause goal**, `-XX:MaxGCPauseMillis=200` by default. It is a goal and not a guarantee. When the old
generation has reached a part of the heap, at the start 45 percent
(`-XX:InitiatingHeapOccupancyPercent`), G1 marks live objects **concurrently**, while the program goes on. After
that **mixed collections** clean the regions with the most garbage first, which explains the name.

An object that is as large as half a region or larger is **humongous**. G1 puts it directly into one or more free regions
next to each other, which count as old. The rest of the last region stays unused. With 1 MB regions an array of 600 KB is
already humongous. Many such objects can cause problems, and a larger `-XX:G1HeapRegionSize` can help.

If G1 cannot free memory fast enough, it falls back to a **full GC**, a long stop-the-world collection. Since Java 10 it
uses several threads for it. Full collections in the log of a G1 program are a warning sign and not normal operation.

### ZGC

**ZGC** does almost all its work, also moving objects, while the program runs. Its pauses are normally shorter than one
millisecond and don't grow with the size of the heap, which can be up to 16 TB. The price is some throughput, because the
program executes a small check, a **load barrier**, when it reads a reference from the heap.

In Java 21 ZGC exists in two versions. `-XX:+UseZGC` alone selects the older one **without generations**.
`-XX:+UseZGC -XX:+ZGenerational` selects **generational ZGC**, which is new in Java 21 and collects young objects more
often. It needs less memory and processor time for most programs. In Java 23 the generational version became the default.

If a program creates objects faster than ZGC can free memory, single threads have to wait for memory. This is called an
**allocation stall** and appears in the GC log. More heap or a lower allocation rate helps.

### Shenandoah and Epsilon

**Shenandoah** has the same goal as ZGC: it moves objects while the program runs, so its pauses are independent of the heap
size. Unlike ZGC it works with compressed oops. In Java 21 it has no generations. OpenJDK contains it, but the builds of
Oracle don't.

**Epsilon** is an experimental collector that never frees memory. It is used for tests and for very short programs. When
the heap is full, the JVM ends. The older CMS collector was removed in Java 14, and its flag `-XX:+UseConcMarkSweepGC`
prevents Java 21 from starting.

### Which one the JVM chooses

Without a flag, HotSpot takes G1 on a machine that it regards as a server: at least two processors and about 1,792 MB of
memory. On a smaller machine or in a small container it silently takes **Serial**. This surprises many people: a
container with one processor uses Serial even if it has a lot of memory. The first line of `-Xlog:gc` shows the collector,
for example "Using G1" or "Using Serial".

## 9. Heap settings and containers

### Flags

Options that start with `-X` are non-standard, and options with `-XX:` are for experts and may change between versions.
Boolean `-XX` options are switched on with a plus and off with a minus, for example `-XX:+UseZGC` and
`-XX:-UseCompressedOops`. Others take a value: `-XX:MaxGCPauseMillis=100`. A misspelled option stops the JVM with the
message "Unrecognized VM option".

| Flag | Meaning | Default |
|---|---|---|
| `-Xms` | heap size at the start | 1/64 of the memory |
| `-Xmx` | maximum heap size | 1/4 of the memory |
| `-Xmn` | size of the young generation | chosen by the collector |
| `-Xss` | stack size of a platform thread | 1 MB on 64-bit Linux |
| `-XX:MaxMetaspaceSize` | limit for metaspace | no limit |
| `-XX:MaxDirectMemorySize` | limit for direct buffers | the maximum heap size |
| `-XX:+HeapDumpOnOutOfMemoryError` | write a heap dump at an `OutOfMemoryError` | off |

Sizes use the units `k`, `m` and `g`, without a space or an equals sign: `-Xmx2g`. JVM options must stand **before** the
class name or `-jar`. In `java -jar app.jar -Xmx2g` the option is only an argument for `main` and has no effect on the
heap. The environment variable `JAVA_TOOL_OPTIONS` can add options when the command line cannot be changed; the JVM then
prints "Picked up JAVA_TOOL_OPTIONS".

If `-Xms` is larger than `-Xmx`, the JVM does not start. Servers often use the **same value** for both. The heap then
never has to grow or shrink, and a lack of memory shows up at the start and not under load.

### How large should the heap be

A heap that is too small causes frequent collections and in the end an `OutOfMemoryError`. A larger heap makes collections
less frequent. It does not make a young collection longer by itself, because the cost follows the live objects. A good
start is to look at the memory in use **after a full collection**, the live set, and to give the heap three to four times
as much.

### Containers

HotSpot recognizes the limits of a Linux container, and `-XX:+UseContainerSupport` is on by default. The default heap is
calculated from the memory limit of the container and not from the memory of the host. In a container with 1 GB of memory
the maximum heap is by default only 256 MB.

`-XX:MaxRAMPercentage=75` gives the heap 75 percent of the container memory. The default is 25. The advantage over `-Xmx`
is that the heap follows when the limit of the container changes. If both options are set, `-Xmx` wins. The name of
`-XX:MinRAMPercentage` is misleading: it is not a minimum but sets the **maximum** heap for very small containers of up to
about 250 MB, and its default is 50.

A heap that is almost as large as the container is dangerous, because metaspace, stacks, code cache and direct memory need
space too. If the process exceeds the limit, the Linux kernel kills it. The container ends with exit code **137**, and
there is **no** `OutOfMemoryError`, no stack trace and no heap dump. An `OutOfMemoryError`, in contrast, comes from the JVM
itself when one of its own limits is reached.

## 10. StackOverflowError and OutOfMemoryError

### StackOverflowError

A `StackOverflowError` is thrown when the stack of a thread has no space for another frame. The usual reason is a recursion
without an end, or with an end that is reached too late. Typical hidden cases are a `toString()` that calls itself through
two objects that refer to each other, and a setter that calls itself. The next program ends with this error:

```java throws
int count(int n) {
    return 1 + count(n + 1);
}
System.out.println(count(0));
```

With the default stack a simple method reaches a depth of some ten thousand calls. The exact number depends on the size of
the frames and on whether the method is compiled, so it differs from run to run. `-Xss4m` allows a deeper recursion, but
an endless one fails all the same.

Java does not turn tail calls into loops, so a very deep recursion has to be written as a loop. If the algorithm needs to
remember open work, an `ArrayDeque` on the heap can replace the call stack. The example adds up nodes that are nested
1,000,000 levels deep, which is far too much for a recursive method with the default stack.

```java
record Node(int value, Node next) { }
Node top = null;
for (int i = 0; i < 1_000_000; i++) top = new Node(1, top);
Deque<Node> open = new ArrayDeque<>(List.of(top));
long sum = 0;
while (!open.isEmpty()) {
    Node n = open.pop();
    sum += n.value();
    if (n.next() != null) open.push(n.next());
}
System.out.println(sum);
```
```output
1000000
```

The stack trace of a `StackOverflowError` contains at most 1,024 lines by default (`-XX:MaxJavaStackTraceDepth`), so the
first call that started the recursion is often missing. The repeating group of lines shows the cause.

### The kinds of OutOfMemoryError

`OutOfMemoryError` has different causes, and the text of its message tells which memory is missing:

| Message | Cause |
|---|---|
| `Java heap space` | the heap is full of reachable objects, or one object is too large |
| `GC overhead limit exceeded` | the collector works almost all the time and frees almost nothing |
| `Metaspace` | too many classes for `-XX:MaxMetaspaceSize` |
| `Requested array size exceeds VM limit` | an array longer than HotSpot supports |
| `unable to create native thread` | the operating system refuses a new thread |
| `Cannot reserve ... bytes of direct buffer memory` | the limit for direct buffers is reached |

"GC overhead limit exceeded" comes from the **Parallel** collector in Java 21. It is thrown when more than 98 percent of the
time is spent on garbage collection and less than 2 percent of the heap is freed. With G1 or Serial the same program ends
with "Java heap space".

More heap does not help against "unable to create native thread". The error is caused by the thread or process limit of the
operating system or by missing native memory, and a larger heap even leaves less memory for stacks. A thread pool with a
fixed size solves the usual cause, too many threads.

The length of an array is an `int`, so a `long` length does not compile. The first example below is rejected by the
compiler because of a possible lossy conversion:

```java error
int[] data = new int[3_000_000_000L];
```

HotSpot does not even support the full `int` range: an array of `Integer.MAX_VALUE` elements fails with any heap size. The next program catches this error
to print its message. It is one of the few cases in which such a `catch` is harmless, because nothing was allocated.

```java
try {
    byte[] data = new byte[Integer.MAX_VALUE];
} catch (OutOfMemoryError e) {
    System.out.println(e.getMessage());
}
```
```output
Requested array size exceeds VM limit
```

### What happens after an OutOfMemoryError

An `OutOfMemoryError` does not end the JVM automatically. Only the thread that receives it fails, and the others go on. The
thread that gets the error is not always the guilty one: it may need just a few bytes after another part of the program
has filled the heap. The program is then in an uncertain state, and a server should be restarted.

`-XX:+ExitOnOutOfMemoryError` ends the JVM at the first such error, with exit code 3, so that a container platform starts
it again. `-XX:+HeapDumpOnOutOfMemoryError` writes a file with the content of the heap first, and `-XX:HeapDumpPath`
sets its place. Both options can be used together.

## 11. Memory leaks

### What a leak is in Java

In Java a **memory leak** is an object that the program does not need any more but that is still reachable. The garbage
collector cannot help, because it only knows reachability and not intention. The sign of a leak is a memory use after each
full collection that rises all the time. Memory that rises and falls again after a collection is normal.

The class below shows the most frequent memory leak, a static collection that only grows. Every request adds an entry, and
nothing removes one. A map with a size limit, entries with an expiry time, or a cache library solves the problem.

```java compile
class RequestLog {
    private static final Map<String, byte[]> BODIES = new HashMap<>();
    static void handle(String id, byte[] body) {
        BODIES.put(id, body);          // never removed: a leak
    }
}
```

### Typical causes

- **Static collections and caches** without a limit.
- **Listeners** that are registered and never removed. The event source keeps the listener and everything it refers to.
- **ThreadLocal values** in the threads of a pool. The thread lives on, and so does the value, until `remove()` is called.
- **Inner classes.** An instance of a non-static inner class can hold the outer object. If it lives longer than the
  outer object, for example as a task of a timer, the outer object stays too. A static nested class has no such reference.
- **Keys without equals and hashCode.** A `HashMap` cannot find such entries again and collects duplicates.
- **Class loaders.** One object that is still referenced from outside keeps its class, the class loader and all other
  classes of an old application version in memory.

A lambda keeps only what it uses. If its body reads a field or calls an instance method of the surrounding object, it holds
`this`. If it uses only parameters and local variables, it does not hold the surrounding object.

A self-written data structure can leak as well. In the stack below, `pop()` lowers the size, but the array still refers to the
removed object. The line `items[size] = null` releases it. Without that line the object would stay in memory until
another `push` writes to the same place.

```java
class SimpleStack {
    private final Object[] items = new Object[100];
    private int size;
    void push(Object o) { items[size++] = o; }
    Object pop() {
        Object top = items[--size];
        items[size] = null;            // remove the obsolete reference
        return top;
    }
}
SimpleStack stack = new SimpleStack();
stack.push("a");
System.out.println(stack.pop());
```
```output
a
```

### Finding a leak

A **heap dump** is a file with all objects of the heap and their references. Tools such as Eclipse MAT or VisualVM open it.
Two sizes are important there: the **shallow size** is the memory of the object itself, and the **retained size** is the
memory that would become free if the object were removed. A map with a small shallow size and a huge retained size is a
typical finding. The path to the GC roots then shows who holds the object.

A quicker first look is a **class histogram**, a list with the number of instances and bytes per class. Two histograms
with some time between them show which class grows. Large numbers of `byte[]` and `String` are normal in nearly every
program and don't say anything about the cause by themselves.

## 12. Soft, weak and phantom references, Cleaner

### Four strengths

A normal reference in a variable or a field is a **strong** reference. The package `java.lang.ref` offers three weaker
kinds. They are objects that hold another object without keeping it alive like a strong reference:

| Kind | When the object can be removed | `get()` | Typical use |
|---|---|---|---|
| `SoftReference` | when memory is short | the object or `null` | simple caches |
| `WeakReference` | at the next collection that finds it | the object or `null` | extra data for objects |
| `PhantomReference` | tells that the object is gone | always `null` | cleaning up resources |

An object that is only **weakly** reachable is removed by the next garbage collection that examines it. As long as one
strong reference exists, a `WeakReference` has no effect. In the example the first `get()` still finds the object, because
the variable `data` refers to it. After `data = null` and a collection, `get()` returns `null`. The call of `System.gc()`
is used here only for the demonstration, and the output is typical for HotSpot and not guaranteed by the specification.

```java
Object data = new Object();
WeakReference<Object> ref = new WeakReference<>(data);
System.gc();
System.out.println(ref.get() == data);
data = null;
System.gc();
System.out.println(ref.get());
```
```output
true
null
```

> Common mistake: calling `ref.get()` twice, as in `if (ref.get() != null) ref.get().run()`. The object can be removed
> between the two calls. Store the result in a local variable first; this strong reference keeps the object alive.

All soft references to softly reachable objects are guaranteed to be cleared before the JVM throws an `OutOfMemoryError`.
Otherwise the specification leaves the time open. HotSpot keeps a softly reachable object for about one second per free
megabyte of heap after its last use (`-XX:SoftRefLRUPolicyMSPerMB=1000`). Caches with soft references are therefore hard to
control, and a cache with a fixed maximum size is usually better.

### WeakHashMap

A `WeakHashMap` holds its **keys** with weak references. When a key is no longer strongly reachable anywhere else, its
entry disappears from the map. The **values** are held strongly. If a value refers to its own key, directly or indirectly,
the entry can never disappear.

String literals and small boxed numbers are bad keys for a `WeakHashMap`, because the string pool and the `Integer` cache
keep them reachable. A `WeakHashMap` compares keys with `equals`, as a `HashMap` does. It is not a general cache: entries
can disappear at the next collection, even if there is a lot of free memory.

The map in the example starts with two entries. The key `new Object()` has no other reference, so its entry is gone after
a collection. The literal `"fixed"` stays. The short pause gives the JVM time to report the cleared reference; as always
with `System.gc()`, the specification does not guarantee this output.

```java
Map<Object, String> map = new WeakHashMap<>();
map.put(new Object(), "temporary");
map.put("fixed", "permanent");
System.out.println(map.size());
System.gc();
Thread.sleep(200);
System.out.println(map);
```
```output
2
{fixed=permanent}
```

### Reference queues and phantom references

A `ReferenceQueue` tells a program which references were cleared. It is passed to the constructor of the reference object.
After the collector has cleared a weak reference, it puts the `WeakReference` object itself into the queue, and the
program can read it with `poll()` or `remove()`.

A `PhantomReference` always needs a queue to be useful, and its `get()` always returns `null`. For this reason nobody can
make the object reachable again. It is the basis for safe cleaning up after an object has gone.

### Why finalizers are deprecated

The method `finalize()` of `Object` was meant for releasing resources before an object is removed. It has been deprecated
since Java 9 and marked for removal since Java 18. Its problems are:

- Nobody knows when it runs, or whether it runs at all.
- It can store `this` in a static field and so bring the object back to life.
- Objects with a finalizer need at least two collections before their memory is free.
- Exceptions in it are ignored.

Java 21 still runs finalizers by default. The option `--finalization=disabled` switches them off, so that a program can be
tested without them. Resources such as files and connections should be closed with `close()` and try-with-resources.

### Cleaner

`java.lang.ref.Cleaner` (since Java 9) is the replacement for cases in which the caller might forget to call `close()`. An
object registers a cleaning action. The action runs at most once: either when the program calls `clean()`, or in a daemon
thread of the cleaner after the object has become phantom reachable.

The action must not refer to the object itself; otherwise the object stays reachable forever and is never cleaned. A
lambda that uses a field of the object is such a mistake. The action below is therefore a separate record that gets only
the name. In the example `close()` calls `clean()` twice, and the message appears once.

```java
record Release(String name) implements Runnable {
    public void run() { System.out.println("released " + name); }
}
class Resource implements AutoCloseable {
    private static final Cleaner CLEANER = Cleaner.create();
    private final Cleaner.Cleanable cleanable;
    Resource(String name) { cleanable = CLEANER.register(this, new Release(name)); }
    public void close() { cleanable.clean(); }
}
Resource r = new Resource("buffer");
r.close();
r.close();
```
```output
released buffer
```

A `Cleaner` is only a safety net. As with finalizers, the time of the automatic cleaning is unknown, and at the end of the
JVM it is not guaranteed that the actions run.

## 13. Tools for a running JVM

### Command line tools of the JDK

The JDK contains several tools for a running Java process. They are in the `bin` folder of the JDK, and a pure JRE does not
have them. They need the process id, which `jps` or `jcmd` without arguments shows, and they normally have to run as the
same user as the Java process.

| Tool | Use |
|---|---|
| `jps` | list the Java processes |
| `jcmd` | send many kinds of commands to a JVM; can replace most of the other tools |
| `jstack` | thread dump: what every platform thread is doing |
| `jmap` | heap dump and class histogram |
| `jstat` | numbers about the heap and the collections, repeated in an interval |
| `jfr` | read files of the JDK Flight Recorder |

`jcmd <pid> help` lists the commands that a JVM supports. The most useful ones are these:

```text
jcmd 4711 GC.heap_dump /tmp/heap.hprof     write a heap dump
jcmd 4711 GC.class_histogram               instances and bytes per class
jcmd 4711 Thread.print                     thread dump
jcmd 4711 VM.flags                         flags that are in effect
jcmd 4711 JFR.start duration=60s filename=/tmp/rec.jfr
```

By default `GC.heap_dump` runs a full collection first, so that the file contains only live objects. With the option
`-all` it writes unreachable objects as well. With `jmap` the default is the other way round:
`jmap -dump:format=b,file=heap.hprof <pid>` writes all objects, and `-dump:live,...` only the live ones. A heap dump stops
the program while it is written, and the file is about as large as the used heap. It can contain passwords and personal
data, so it has to be protected.

### Watching the collector

`jstat -gcutil <pid> 1000` prints one line per second. The columns `E` and `O` show how full Eden and the old generation are
in percent, `YGC` and `FGC` count the young and full collections, and `GCT` is the total time in seconds. An `O` near 100
together with a rising `FGC` shows a heap that is too small or a leak.

The **GC log** is switched on with `-Xlog:gc`, and `-Xlog:gc*` gives more details. A typical form for a server is
`-Xlog:gc*:file=gc.log:time,uptime:filecount=5,filesize=10m`. It writes the time to each line, starts a new file after
10 MB and keeps five older files. The log costs almost nothing and can stay on in production. This is a typical line of G1:

```text
[0.116s][info][gc] GC(1) Pause Young (Normal) (G1 Evacuation Pause) 124M->1M(256M) 1.553ms
```

The numbers in such a line of the GC log mean: the heap contained 124 MB before the collection and 1 MB after it, the
current size of the whole heap is 256 MB, and the program was stopped for 1.553 milliseconds. `GC(1)` is the number of the
collection, counted from 0.

The flags for GC logs were changed in Java 9. `-XX:+PrintGCDetails` still works in Java 21 with a warning, but
`-XX:+PrintGCDateStamps` is no longer known, and the JVM does not start with it. Old start scripts often fail for this
reason after an upgrade from Java 8.

### JDK Flight Recorder

The **JDK Flight Recorder** (JFR) records events inside the JVM: collections, locks, input and output, exceptions, allocation
and samples of running methods. With the default settings its cost is usually about one percent, so it can be used in
production. `-XX:StartFlightRecording=duration=60s,filename=rec.jfr` starts it together with the program. The file is opened
with JDK Mission Control or read with `jfr summary rec.jfr` and `jfr print rec.jfr`.

### Memory outside the heap

If a process uses much more memory than its heap, a heap dump does not show the reason. **Native memory tracking** does. The
program is started with `-XX:NativeMemoryTracking=summary`, and `jcmd <pid> VM.native_memory` then prints the memory of the
heap, the classes, the thread stacks, the code cache and the garbage collector. It is off by default, because it costs some
performance.

### Which tool for which problem

- The program hangs: take several **thread dumps** a few seconds apart and compare them.
- An `OutOfMemoryError: Java heap space`: analyse a **heap dump**.
- Long pauses: read the **GC log**.
- High processor load: record with **JFR** and look at the hot methods.
- The container is killed with exit code 137: compare its limit with the heap size and use **native memory tracking**.

A program can also read such numbers itself. The class `ManagementFactory` in `java.lang.management` returns objects for
memory, threads and collectors, and the same data is available from outside through JMX. The code below prints for each
collector its name, the number of collections and their total time in milliseconds. With G1 in Java 21 the names are
`G1 Young Generation`, `G1 Concurrent GC` and `G1 Old Generation`.

```java
for (var gc : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans())
    System.out.println(gc.getName() + ": " + gc.getCollectionCount()
            + " collections, " + gc.getCollectionTime() + " ms");
```