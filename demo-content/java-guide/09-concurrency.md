---
title: Threads and Concurrency
pdf: Java Guide - 09 Concurrency.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Threads and Concurrency

This chapter covers how Java runs several things at the same time: threads and their life cycle, the ways to protect
shared data, the locks, pools, queues and helpers of `java.util.concurrent`, and the virtual threads of Java 21.

**In this chapter:**

- Creating and starting threads
- Thread states, sleeping, joining and interrupting
- Race conditions and synchronized
- volatile, happens-before and atomic classes
- wait and notify
- Explicit locks and conditions
- Deadlock, livelock and starvation
- Executor services and Future
- Thread pool settings, scheduling and fork/join
- CompletableFuture
- Latches, barriers and semaphores
- Concurrent collections and blocking queues
- Virtual threads
- ThreadLocal and thread-safe design

## 1. Creating and starting threads

### Processes and threads

A **process** is a running program with its own memory. A **thread** is one path of execution inside a process. All
threads of a Java process share the heap, so two threads can use the same object. Each thread has its own stack, so a
local variable is never visible to another thread, but the object it refers to can be.

**Concurrency** means that several tasks make progress in overlapping periods of time, even on one processor core that
switches between them. **Parallelism** means that several tasks run at the very same moment, which needs several cores.

A **platform thread** in Java is a thin wrapper around a thread of the operating system, which decides when the thread
runs. For this reason the order in which two independent threads print or change something is not fixed and can differ
from one run to the next.

### Three ways to give a thread its work

The most common way to create a thread is to pass a `Runnable` to the constructor of `Thread`. `Runnable` has one
method, `void run()`, so a lambda fits. The second way is a subclass of `Thread` that overrides `run()`. The third way
is a builder, `Thread.ofPlatform()` or `Thread.ofVirtual()`, added in Java 21. For example,
`Thread.ofPlatform().name("worker-1").start(task)` creates and starts a named platform thread.

A `Runnable` is usually better than a subclass of `Thread`: the same task can be given to a thread or to a pool, and a
class that extends `Thread` cannot extend any other class.

A `Callable<V>` is a task like a `Runnable`, with two differences: its method `call()` returns a value, and it may throw
a checked exception. The constructor of `Thread` does not accept a `Callable`. A `Callable` is given to an executor
service, or it is wrapped in a `FutureTask`, which is a `Runnable` and a `Future` at once.

### start() is not run()

`Thread.start()` creates a new thread of execution, and the new thread calls `run()`. Calling `run()` directly is an
ordinary method call: the code runs in the current thread, and no new thread exists. The following example calls both
methods on threads named `T`. The direct call prints `main`, and only the started thread prints `T`.

```java
Runnable task = () -> System.out.println(Thread.currentThread().getName());
Thread first = new Thread(task, "T");
first.run();
Thread second = new Thread(task, "T");
second.start();
second.join();
```
```output
main
T
```

A `Thread` object can be started only once. A second call of `start()` throws an `IllegalThreadStateException`, also when
the thread has already finished. To run the task again, create a new `Thread` with the same `Runnable`, or use a thread
pool, which reuses its threads for many tasks.

### Thread priorities

The priority of a platform thread is a number from 1 to 10, and the main thread starts with `Thread.NORM_PRIORITY` (5).
`setPriority(11)` throws an `IllegalArgumentException`. A priority is only a hint that the operating system may ignore,
so a program must never depend on priorities to be correct.

### Exceptions in a thread

An exception that leaves `run()` ends only its own thread. It is not passed to the thread that called `start()`, and a
`try` block around `start()` or `join()` does not catch it: `join()` returns normally. By default the stack trace is
printed to `System.err`. A handler set with `t.setUncaughtExceptionHandler((thread, e) -> ...)` receives the failed
thread and the exception instead.

Because `Runnable.run()` declares no checked exception, a lambda for a `Runnable` must handle checked exceptions itself.
`Thread.sleep` declares `InterruptedException`, so the following code does not compile. The same call is allowed in a
`Callable`, because `call()` is declared with `throws Exception`.

```java error
Runnable pause = () -> Thread.sleep(100);
```

## 2. Thread states, sleeping, joining and interrupting

### The six states

`Thread.getState()` returns one of six values of the enum `Thread.State`. There is no state called `RUNNING`: a thread
that is using a core and a thread that is ready and waits for a core are both `RUNNABLE`.

| State | When a thread has it |
|---|---|
| `NEW` | Created, but `start()` was not called |
| `RUNNABLE` | Running, or ready to run |
| `BLOCKED` | Waits to enter a `synchronized` block or method |
| `WAITING` | In `wait()`, `join()` or `LockSupport.park()` without a time limit |
| `TIMED_WAITING` | In `sleep`, or in `wait`, `join` or `parkNanos` with a time limit |
| `TERMINATED` | `run()` has ended, normally or with an exception |

`BLOCKED` and `WAITING` are easy to confuse. A thread is `BLOCKED` only while it waits for the monitor of a
`synchronized` block that another thread holds. A thread that waits for a `ReentrantLock` is `WAITING`, because such a
lock parks the thread.

A thread leaves `NEW` with `start()` and never returns to it, and `TERMINATED` is final. `isAlive()` returns `true`
only between these two states: it is `false` before `start()` and again after the thread has ended.

### sleep

`Thread.sleep(millis)` pauses the **current** thread for at least the given time, subject to the precision of the system
timer. `sleep` is a static method, so `otherThread.sleep(1000)` pauses the thread that executes the line and not the
other one. A sleeping thread keeps all monitors and locks it holds, so sleeping inside a `synchronized` block makes every
other thread wait that needs the same monitor.

### join

`t.join()` lets the current thread wait until the thread `t` has ended. `t.join(500)` waits at most 500 milliseconds and
then returns without an exception, so the caller has to check `t.isAlive()` to see whether the thread really ended. A
`join()` on a thread that was never started returns immediately, because such a thread is not alive. After `join()` has
seen the end of a thread, everything that thread wrote is visible to the waiting thread.

### Interrupting a thread

Interruption is a polite request to stop. `t.interrupt()` sets the **interrupt status** of the thread `t`, a boolean
flag. It does not end the thread, and code that never looks at the flag simply goes on. If the thread is blocked in
`sleep`, `wait` or `join`, the method ends early with an `InterruptedException`. Most blocking methods of
`java.util.concurrent`, such as `BlockingQueue.take()`, react in the same way.

A method that throws an `InterruptedException` **clears** the interrupt status first. In the next example the thread is
interrupted while it sleeps, and in the `catch` block `isInterrupted()` is already `false`. The code sets the flag again
with `Thread.currentThread().interrupt()`, so that callers higher up can still see the request.

```java
Thread t = new Thread(() -> {
    try {
        Thread.sleep(60_000);
    } catch (InterruptedException e) {
        System.out.print(Thread.currentThread().isInterrupted() + " ");
        Thread.currentThread().interrupt();
        System.out.println(Thread.currentThread().isInterrupted());
    }
});
t.start();
t.interrupt();
t.join();
```
```output
false true
```

Two methods read the interrupt status and differ in one important point. The instance method `isInterrupted()` only reads
the flag. The static method `Thread.interrupted()` reads the flag of the current thread **and clears it**, so a second
call directly after the first returns `false`.

> Common mistake: an empty `catch (InterruptedException e) { }`. The request to stop is lost, and a loop around the
> `sleep` keeps running. Either declare the exception and pass it on, or restore the flag and leave the loop.

A long computation without blocking calls has to check the flag itself, for example with
`while (!Thread.currentThread().isInterrupted()) { ... }`. The old method `Thread.stop()` is not an alternative: since
Java 20 it only throws an `UnsupportedOperationException`.

### Daemon threads

The JVM starts its shutdown when the last **non-daemon** thread has ended. Daemon threads don't keep the program alive.
They are cut off at that point, and their `finally` blocks are not guaranteed to run. Daemon threads suit background
help such as a cache cleaner, but not work that has to be completed, such as writing a file.

A new platform thread inherits the daemon status of the thread that creates it, and the main thread is not a daemon.
`setDaemon(true)` must be called before `start()`; calling it on a running thread throws an
`IllegalThreadStateException`.

## 3. Race conditions and synchronized

### What a race condition is

A **race condition** exists when the result of a program depends on the timing of its threads. The classic case is
`count++` on a shared field. The expression looks like one step but consists of three: read the value, add one, write
the value. Two threads can both read 5 and both write 6, and then one increment is lost. Such a **lost update** causes no
exception, only a wrong number.

A second typical form is **check-then-act**. In `if (instance == null) instance = new Service()` another thread can run
the same check before the assignment, and two objects are created. The two steps have to be made atomic: no other thread
may come in between.

In the following example two threads increment the same counter 100,000 times each. Without `synchronized` on `add()` the
printed total would usually be below 200,000 and different in each run. With it the result is always correct.

```java
class Counter {
    private int value;
    synchronized void add() { value++; }
    synchronized int get() { return value; }
}
Counter counter = new Counter();
Runnable work = () -> { for (int i = 0; i < 100_000; i++) counter.add(); };
Thread a = new Thread(work), b = new Thread(work);
a.start(); b.start();
a.join(); b.join();
System.out.println(counter.get());
```
```output
200000
```

### Monitors

Every Java object has a **monitor**, also called its intrinsic lock. A `synchronized (obj) { ... }` block first acquires
the monitor of `obj` and releases it at the end of the block. Only one thread at a time can own a monitor. The monitor is
released on every way out of the block: normal end, `return`, `break` and exceptions. No `finally` is needed.

A `synchronized` method is a short form for a block around the whole body. An instance method declared as
`synchronized void m()` locks the object `this`. A `static synchronized void m()` locks the `Class` object, for example
`Counter.class`.

An instance method and a static method of the same class that are both `synchronized` do **not** exclude each other,
because one locks `this` and the other locks the `Class` object. If both change the same static field, the field is not
protected. Two different objects of a class also have two different monitors, so `a.m()` and `b.m()` can run at the same
time.

A monitor protects data only if **every** access uses the same monitor. A thread that calls a method without
`synchronized` is not stopped by a thread inside a `synchronized` method of the same object. That is why the read method
of a counter needs `synchronized` too, and not only the method that writes.

`synchronized` can be used only on methods and as a block. A constructor or a field cannot be declared `synchronized`.
The lock expression of a block must be a reference, so `synchronized (5)` does not compile. A `null` lock object compiles
but throws a `NullPointerException` at run time.

### Monitors are reentrant

A thread that already owns a monitor can enter another block with the same monitor without waiting, so a `synchronized`
method can call another `synchronized` method of the same object. The JVM counts the entries and releases the monitor
when the count returns to zero. If monitors were not reentrant, such a thread would wait for itself forever.

### Choosing the lock object

A `private final Object lock = new Object();` is the safest lock object. Code outside the class cannot lock it, and the
reference cannot change. Locking `this` works too, but any code that has the object can also lock it.

A `String` literal is a bad lock object: it is shared by the whole program because of the string pool, so two unrelated
classes that lock `"LOCK"` block each other. Boxed values such as `Integer` have the same problem. A non-final field is
dangerous because after an assignment the threads lock two different objects.

## 4. volatile, happens-before and atomic classes

### The visibility problem

Without synchronization, a thread is not guaranteed to see a value that another thread wrote. The compiler may keep a
field in a register or change the order of independent operations, and processors have buffers and caches. Take a worker
with a normal field `boolean running` and the loop `while (running) { }`. When another thread sets `running = false`, the
worker may never see it: the JIT compiler is allowed to read the field once and to make the loop endless.

Declaring the field as `private volatile boolean running` repairs this worker. A read of a `volatile` field always sees
the latest write to it by any thread. Reads and writes of volatile fields are also not reordered with each other.

### What volatile does and does not do

`volatile` gives visibility and ordering, but it does not make compound actions atomic. `volatile int count; count++`
still loses updates, because the read and the write are two separate steps. A volatile field is right when one thread
writes and others only read, or when the new value does not depend on the old one, as with a stop flag.

`volatile` can be used only for fields. A local variable cannot be volatile, because no other thread can see it. A field
that is both `final` and `volatile` does not compile. For an array field, `volatile` applies to the reference only and
not to the elements; `AtomicIntegerArray` and `AtomicReferenceArray` offer volatile access to single elements.

The specification allows a write to a non-volatile `long` or `double` to happen in two halves of 32 bits, so another
thread could see half of the old and half of the new value. Reads and writes of `volatile long` and `volatile double`, of
all other primitive types and of references are always atomic.

### The happens-before relation

The **Java Memory Model** defines what a thread may see with the relation *happens-before*. If a write happens-before a
read, the read sees that write or a later one. If two threads access the same variable, at least one of them writes, and
there is no happens-before order between the accesses, the program has a **data race**, and surprising values are
allowed. The most useful rules are:

- Within one thread, each action happens-before the later actions in program order.
- The release of a monitor happens-before every later acquisition of the same monitor.
- A write to a `volatile` field happens-before every later read of the same field.
- `t.start()` happens-before every action in the thread `t`.
- All actions in a thread `t` happen-before another thread returns from `t.join()`.
- Putting an object into a concurrent collection happens-before another thread takes it out.

The relation is **transitive**, which makes a volatile flag useful for other data. Suppose a writer runs `data = 42;` and
then `ready = true;`, where only `ready` is volatile. A reader that waits with `while (!ready) Thread.onSpinWait();` and
then reads `data` is guaranteed to see 42, although `data` itself is not volatile. If the writer exchanged its two
assignments, the guarantee would be gone.

### Safe publication and final fields

An object is **safely published** when other threads that get its reference also see its fields completely initialized.
Safe ways are a `static` initializer, a `volatile` or `final` field, a field guarded by a lock, and a concurrent
collection.

`final` fields have a special guarantee. When a constructor has ended, every thread that gets a reference to the object
sees the right values of its final fields, even without synchronization. This is why immutable objects are thread-safe.
The guarantee is lost if the constructor lets `this` escape, for example by registering itself as a listener.

**Double-checked locking** creates an object lazily and avoids the lock after the first use: it tests the field for
`null`, enters a `synchronized` block, tests the field again, and only then creates the object. It is correct only with a
`volatile` field. Without it, another thread could get a reference to an object that is not completely initialized.

A simpler lazy singleton is the **holder idiom**: a private static nested class with the field
`static final Service INSTANCE = new Service();`. The JVM guarantees that a class is initialized at its first use and by
only one thread, so neither `volatile` nor `synchronized` appears in the code.

### Atomic classes

The package `java.util.concurrent.atomic` contains classes for single values with atomic read-modify-write operations:
`AtomicInteger`, `AtomicLong`, `AtomicBoolean`, `AtomicReference<V>` and array versions. They use the
**compare-and-set** (CAS) operation of the processor and take no lock. `compareAndSet(expected, newValue)` writes only if
the current value is the expected one, and returns whether it did.

The names of the methods tell which value is returned. `getAndIncrement()` returns the old value, like `i++`, and
`incrementAndGet()` returns the new value, like `++i`. The example starts with 5. The first call returns 5 and stores 6,
the second one stores and returns 7. The first `compareAndSet` fails because the value is 7 and not 5.

```java
AtomicInteger n = new AtomicInteger(5);
System.out.println(n.getAndIncrement());
System.out.println(n.incrementAndGet());
System.out.println(n.compareAndSet(5, 100) + " " + n.get());
System.out.println(n.compareAndSet(7, 100) + " " + n.get());
System.out.println(n.updateAndGet(x -> x / 3));
```
```output
5
7
false 7
true 100
33
```

The function passed to `updateAndGet`, `getAndUpdate` or `accumulateAndGet` has to be free of side effects. If another
thread changes the value in the meantime, the CAS fails and the function is called again with the new value. A function
that sends an email could therefore send it twice.

`compareAndSet` on an `AtomicReference` compares with `==` and not with `equals`. A CAS also does not notice when a value
changed from A to B and back to A, the so-called **ABA problem**. `AtomicStampedReference` solves it with an extra
integer stamp that is compared together with the reference.

`LongAdder` is faster than `AtomicLong` when many threads add to one counter all the time, because it spreads the
additions over several internal cells and adds them up in `sum()`. It has no `compareAndSet` and no `incrementAndGet`, so
it fits statistics, while `AtomicLong` fits unique ids.

## 5. wait and notify

### How they work

`wait()`, `notify()` and `notifyAll()` are methods of `Object`. They let threads that use the same monitor wait for a
condition. A thread must own the monitor of the object on which it calls one of them; otherwise the call throws an
`IllegalMonitorStateException`. The compiler does not check this: `new Object().notify()` outside a `synchronized` block
compiles and fails at run time.

`lock.wait()` does three things: it releases the monitor of `lock`, it suspends the thread, and before it returns it
acquires the monitor again. `Thread.sleep()` is different, because it needs no monitor and releases none. `wait()`
releases only the monitor of `lock`. If the thread also holds other monitors, it keeps them while it waits, which can
block other threads.

### Always wait in a loop

A call of `wait()` belongs in a `while` loop that checks the condition, never in an `if`. There are two reasons. A thread
can wake up without any `notify`, which is called a **spurious wakeup** and is allowed by the specification. And between
the notification and the moment when the waiting thread has the monitor again, a third thread can change the condition.

The class below is a gate that starts closed. `pass()` waits until the gate is open, and `open()` changes the field and
wakes all waiting threads. The program works in both orders: if `open()` runs first, `pass()` finds the condition true and
does not wait at all.

```java
class Gate {
    private boolean open;
    synchronized void open() { open = true; notifyAll(); }
    synchronized void pass() throws InterruptedException {
        while (!open) wait();
        System.out.println("passed");
    }
}
Gate gate = new Gate();
Thread opener = new Thread(gate::open);
opener.start();
gate.pass();
```
```output
passed
```

### notify or notifyAll

`notify()` wakes one thread that waits on the object, and the specification does not say which one. `notifyAll()` wakes
all of them; they check their conditions one after the other. `notifyAll()` is the safe choice when threads wait for
**different** conditions on the same object, because `notify()` could wake a thread whose condition is still false.

Neither `notify()` nor `notifyAll()` releases the monitor. The woken threads can continue only when the notifying thread
has left its `synchronized` block. A notification is also not stored: if no thread is waiting at that moment, it has no
effect, and a thread that calls `wait()` later does not receive it.

## 6. Explicit locks and conditions

### ReentrantLock

`ReentrantLock` implements the interface `Lock` and gives the same mutual exclusion and visibility as `synchronized`. It
is not bound to a block, so the program has to release it itself. The rule is to call `lock()` directly before the `try`
and `unlock()` in the `finally` block. If `unlock()` is missing on one path, for example after an exception, all other
threads wait forever. In the example `sell` returns `true` for the first seven pieces and `false` for the second seven,
and `finally` releases the lock both times.

```java
class Stock {
    private final ReentrantLock lock = new ReentrantLock();
    private int pieces = 10;
    boolean sell(int n) {
        lock.lock();
        try {
            if (pieces < n) return false;
            pieces -= n;
            return true;
        } finally { lock.unlock(); }
    }
}
Stock stock = new Stock();
System.out.println(stock.sell(7) + " " + stock.sell(7));
```
```output
true false
```

### What ReentrantLock can do that synchronized cannot

- `tryLock()` takes the lock only if it is free right now and returns `true` or `false` without waiting.
- `tryLock(2, TimeUnit.SECONDS)` waits for a limited time.
- `lockInterruptibly()` can be ended by an interrupt. A thread that waits for a `synchronized` block cannot.
- `new ReentrantLock(true)` creates a **fair** lock that prefers the thread that has waited longest.
- One lock can have several `Condition` objects.

The default `ReentrantLock` is unfair: a thread that arrives at the right moment may take the lock before threads that
wait. Fair locks have a clearly lower throughput. The method `tryLock()` without arguments ignores fairness even on a
fair lock.

`ReentrantLock` counts how often its owner has locked it, and it is free only after the same number of `unlock()` calls.
A thread that calls `unlock()` without owning the lock gets an `IllegalMonitorStateException`.

`synchronized` stays the better default, because the release cannot be forgotten. `ReentrantLock` is chosen when one of its
extra features is needed, or for long blocking sections in virtual threads on Java 21.

### Conditions

A `Condition` belongs to a `Lock` and is created with `lock.newCondition()`. Its methods are `await()`, `signal()` and
`signalAll()`, which correspond to `wait()`, `notify()` and `notifyAll()`. A thread must hold the lock when it calls
them; otherwise an `IllegalMonitorStateException` is thrown. `await()` releases the lock, and it also has to be called in
a loop.

With two conditions on one lock a bounded buffer can wake exactly the right group of threads. `put` waits on `notFull`
and signals `notEmpty`; `take` waits on `notEmpty` and signals `notFull`. With a single monitor both groups would wait in
the same set, and `notifyAll()` would be necessary.

### ReadWriteLock

A `ReentrantReadWriteLock` is a pair of locks. Many threads can hold the **read lock** at the same time, as long as no
thread holds the **write lock**. The write lock is exclusive. The pair is useful when reads are frequent and not very
short, and writes are rare.

A thread that holds the write lock may also take the read lock and then release the write lock. This is called
**downgrading**. The opposite, **upgrading**, is not possible: a thread that holds the read lock and calls
`writeLock().lock()` waits forever, because it waits for its own read lock to be released. In the example `tryLock()` is
used, so the failed upgrade is visible as `false` and not as a hanging program.

```java
ReadWriteLock rw = new ReentrantReadWriteLock();
rw.readLock().lock();
System.out.println("upgrade: " + rw.writeLock().tryLock());
rw.readLock().unlock();
rw.writeLock().lock();
System.out.println("downgrade: " + rw.readLock().tryLock());
```
```output
upgrade: false
downgrade: true
```

Only the write lock supports conditions. `readLock().newCondition()` throws an `UnsupportedOperationException`.

## 7. Deadlock, livelock and starvation

### How a deadlock happens

A **deadlock** is a situation in which threads wait for each other in a circle, so that none can continue. The usual
cause is two locks taken in different orders. Thread 1 holds lock A and wants B, and thread 2 holds B and wants A. The
JVM does not end a deadlock: threads that wait for monitors stay `BLOCKED` until the process is stopped.

Four conditions have to be true together for a deadlock. If a design removes one of them, no deadlock can occur:

1. **Mutual exclusion**: a resource can be used by one thread only.
2. **Hold and wait**: a thread keeps one resource while it waits for the next.
3. **No preemption**: a resource cannot be taken away from its owner.
4. **Circular wait**: the threads form a circle of waiting.

A typical example is a method `transfer(from, to, amount)` that locks `from` first and `to` second. One thread calls
`transfer(a, b, 10)` while another calls `transfer(b, a, 20)`. Each thread locks its first account and then waits for the
other one. The order of the locks depends on the order of the arguments, and that is the error.

### How to avoid it

The most important technique is a **global lock order**: every thread takes the locks in the same order, for example by
account id. This breaks the circular wait. In the method below, two transfers in opposite directions both lock the
account with the smaller id first, so they cannot block each other forever.

```java compile
class Account { int id; int balance; }
void transfer(Account from, Account to, int amount) {
    Account first = from.id < to.id ? from : to;
    Account second = first == from ? to : from;
    synchronized (first) {
        synchronized (second) {
            from.balance -= amount;
            to.balance += amount;
        }
    }
}
```

Other techniques against deadlocks are:

- Hold only one lock at a time, or replace two locks by one.
- Use `tryLock` with a time limit, and if it fails, release the locks already held and try again later.
- Don't call listeners or other unknown code while holding a lock.

### Deadlocks without two locks

A deadlock can also appear in a thread pool. In a pool with one thread, a task that submits a second task to the same
pool and waits for its `Future` never ends: the second task needs the thread that the first one occupies. Tasks that
wait for other tasks need a separate pool, or they should be combined with `CompletableFuture`.

### Finding a deadlock

A **thread dump** shows deadlocks: `jstack <pid>` prints all platform threads, and for a cycle of monitors HotSpot adds a
part that starts with "Found one Java-level deadlock". A program can check itself with
`ManagementFactory.getThreadMXBean().findDeadlockedThreads()`, which returns the ids of the deadlocked threads, or `null`
if there are none.

### Livelock and starvation

In a **livelock** the threads are not blocked, but they make no progress, because they keep reacting to each other. For
example, two threads both take one lock, fail to get the second, release, and try again at the same moment. A random
pause usually solves it. **Starvation** means that one thread never or very rarely gets what it needs, although others
make progress, for example because of an unfair lock under constant load.

## 8. Executor services and Future

### Why pools

An `ExecutorService` separates the submission of tasks from the threads that run them. Most implementations are thread
pools: a limited number of platform threads takes tasks from a queue. A pool saves the cost of creating a thread for
each task, and it limits how many threads exist.

The class `Executors` has factory methods for common configurations:

| Factory method | Threads | Queue |
|---|---|---|
| `newFixedThreadPool(n)` | at most `n`, they stay alive when idle | unbounded |
| `newCachedThreadPool()` | as many as needed, end after 60 idle seconds | none, tasks are handed over directly |
| `newSingleThreadExecutor()` | one, tasks run one after the other | unbounded |
| `newScheduledThreadPool(n)` | `n` core threads, for delayed and repeated tasks | unbounded, sorted by time |
| `newWorkStealingPool()` | a `ForkJoinPool` with one worker per processor | one queue per worker |
| `newVirtualThreadPerTaskExecutor()` | a new virtual thread for each task | none |

`newFixedThreadPool` can hide an overload: its queue has no limit, so waiting tasks pile up until the memory is used up.
`newCachedThreadPool` has no limit for the number of threads. For a server a `ThreadPoolExecutor` with a bounded queue is
often the better choice.

### execute and submit

`execute(Runnable)` comes from the interface `Executor` and returns nothing. `submit(...)` comes from `ExecutorService`,
accepts a `Runnable` or a `Callable`, and returns a `Future`. For a `Runnable` given to `submit`, `Future.get()` returns
`null` after the task has ended successfully.

The two methods treat exceptions differently. An exception in a task given to `execute` leaves the worker thread and
reaches the uncaught exception handler, which prints a stack trace by default. An exception in a task given to `submit`
is stored in the `Future`, and **nothing is printed**. If nobody calls `get()`, the error is never seen.

In this example the task fails with an `IOException`. The call of `get()` throws an `ExecutionException`, and its cause
is the original exception. The `try` block with resources closes the executor at the end.

```java
try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
    Future<Integer> ok = pool.submit(() -> 6 * 7);
    Future<Integer> bad = pool.submit(() -> { throw new IOException("disk full"); });
    System.out.println(ok.get());
    try {
        bad.get();
    } catch (ExecutionException e) {
        System.out.println(e.getCause());
    }
}
```
```output
42
java.io.IOException: disk full
```

### The Future interface

`Future.get()` blocks until the task has ended. It can throw three exceptions: `ExecutionException` if the task failed,
`InterruptedException` if the waiting thread was interrupted, and the unchecked `CancellationException` if the task was
cancelled. `get(1, TimeUnit.SECONDS)` can also throw a `TimeoutException`. A timeout ends only the waiting. The task
itself keeps running until somebody cancels it.

`cancel(true)` interrupts the thread that runs the task, and `cancel(false)` lets a running task go on. Both prevent a
task that has not started from ever running. `cancel` returns `false` if the task has already completed. After a
successful `cancel`, both `isDone()` and `isCancelled()` return `true`, even if the code of the task does not react to
the interrupt and is still running.

`isDone()` means only that the task is over: it returns `true` after a normal end, an exception or a cancellation. Since
Java 19, `state()` tells these cases apart with `RUNNING`, `SUCCESS`, `FAILED` and `CANCELLED`, and `resultNow()` returns
the result without waiting or throws an `IllegalStateException` if there is none.

### invokeAll and invokeAny

`invokeAll(tasks)` takes a collection of `Callable` objects, waits until **all** have ended, and returns a list of
`Future` objects in the order of the collection, not in the order of completion. Each of them is done, but it may
contain an exception. `invokeAny(tasks)` returns the result of **one** task that succeeded, not a `Future`, and cancels
the others. If all tasks fail, `invokeAny` throws an `ExecutionException`.

### Shutting down

The threads of a normal pool are not daemon threads. A program that creates a fixed pool and never shuts it down does
not end, although `main` has returned. An executor has two methods to stop it:

- `shutdown()` accepts no new tasks. Running and queued tasks are completed. It returns immediately and does not wait.
- `shutdownNow()` accepts no new tasks, interrupts the running ones, and returns a list of the queued tasks that never
  started. A task that ignores interrupts still runs to its end.

Submitting a task after `shutdown()` throws a `RejectedExecutionException`. `awaitTermination(timeout, unit)` waits for
the end of all tasks after a shutdown. It returns `true` if the executor terminated and `false` if the time ran out.
Without a previous `shutdown()` it just waits for the whole time, because a pool does not terminate by itself.

Since Java 19 `ExecutorService` implements `AutoCloseable`. `close()` calls `shutdown()` and then waits, without a time
limit, until all tasks have ended. If the waiting thread is interrupted, `close()` calls `shutdownNow()`. An executor in
a try-with-resources statement therefore has finished all tasks when the statement ends.

## 9. Thread pool settings, scheduling and fork/join

### How ThreadPoolExecutor accepts a task

A `ThreadPoolExecutor` has a **core pool size**, a **maximum pool size**, a keep-alive time and a queue. When a task is
submitted, the executor decides in this order:

1. If fewer threads than the core size exist, it starts a new thread, even if other threads are idle.
2. Otherwise it puts the task into the queue.
3. If the queue is full and fewer threads than the maximum exist, it starts a new thread.
4. If the queue is full and the maximum is reached, it rejects the task.

It is a common error to expect that the pool first grows to its maximum and then uses the queue. Threads above the core
size appear only when the **queue is full**. With an unbounded `LinkedBlockingQueue` the queue is never full, so the
maximum pool size has no effect at all.

The next example uses one core thread, at most two threads and a queue for one task. All tasks wait for a latch, so none
ends early. Task 1 gets the core thread, task 2 goes into the queue, task 3 gets the second thread, and task 4 is
rejected.

```java
CountDownLatch gate = new CountDownLatch(1);
ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 2, 10, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(1));
for (int i = 1; i <= 4; i++) {
    try {
        pool.submit(() -> { gate.await(); return null; });
        System.out.println(i + ": threads " + pool.getPoolSize()
                + ", queued " + pool.getQueue().size());
    } catch (RejectedExecutionException e) {
        System.out.println(i + ": rejected");
    }
}
gate.countDown();
pool.close();
```
```output
1: threads 1, queued 0
2: threads 1, queued 1
3: threads 2, queued 1
4: rejected
```

### Rejection policies

A `RejectedExecutionHandler` decides what happens with a task that a `ThreadPoolExecutor` cannot accept. The class
contains four ready policies:

| Policy | What it does with the new task |
|---|---|
| `AbortPolicy` (default) | throws a `RejectedExecutionException` |
| `CallerRunsPolicy` | runs the task in the thread that submitted it |
| `DiscardPolicy` | drops the task without a message |
| `DiscardOldestPolicy` | drops the oldest task in the queue and tries again |

`CallerRunsPolicy` slows down the producer in a natural way: while the submitting thread runs a task itself, it cannot
submit new ones.

### Idle threads and the size of a pool

Threads above the core size end after they have been idle for the keep-alive time. Core threads stay forever, unless
`allowCoreThreadTimeOut(true)` is set. They are not created with the pool but one by one with the first tasks.

The right pool size depends on the work. For tasks that only compute, about as many threads as processors is best
(`Runtime.getRuntime().availableProcessors()`). For tasks that mostly wait, for example for a database, more threads make
sense, because a waiting thread uses no processor time.

### Scheduled executors

A `ScheduledExecutorService` runs tasks later or repeatedly. `schedule(task, 5, TimeUnit.SECONDS)` runs the task once and
accepts a `Runnable` or a `Callable`. The two methods for repeated tasks differ in what they measure:

- `scheduleAtFixedRate(task, initialDelay, period, unit)` counts from **start to start**. The runs are planned at fixed
  points in time.
- `scheduleWithFixedDelay(task, initialDelay, delay, unit)` counts from the **end** of one run to the start of the next.

Take a task that needs 3 seconds, with a value of 10 seconds. At a fixed rate it starts at 0, 10 and 20 seconds, and with
a fixed delay at 0, 13 and 26 seconds. If a run at a fixed rate takes longer than the period, the next run starts late.
Two runs of the same scheduled task are never active at the same time.

If a repeated task throws an exception, all later runs are **cancelled without a message**. The exception is visible only
through the `ScheduledFuture`. In the example the task fails in its second run, and `get()` reports the error. A task
that has to go on needs a `try`/`catch` around its whole body.

```java
AtomicInteger runs = new AtomicInteger();
try (var timer = Executors.newScheduledThreadPool(1)) {
    ScheduledFuture<?> f = timer.scheduleAtFixedRate(() -> {
        if (runs.incrementAndGet() == 2) throw new IllegalStateException("run 2");
    }, 0, 10, TimeUnit.MILLISECONDS);
    try {
        f.get();
    } catch (ExecutionException e) {
        System.out.println(e.getCause().getMessage() + ", runs: " + runs.get());
    }
}
```
```output
run 2, runs: 2
```

### Fork/join

A `ForkJoinPool` is made for work that is split into smaller parts of the same kind. Each worker thread has its own
double-ended queue. A worker without work **steals** a task from the queue of another worker. A task is written as a
subclass of `RecursiveTask<V>`, which returns a result, or `RecursiveAction`, which does not.

A typical `compute()` method solves small parts directly and splits larger ones into two halves. `left.fork()` queues the
left half for another worker, and `return right.compute() + left.join();` handles the right half in the current thread and
then waits for the left one. The order matters: `left.join() + right.compute()` would wait for the left half first and
only then start the right half, so nothing would run in parallel.

`ForkJoinPool.commonPool()` is shared by the whole program. Parallel streams use it, and so do the `Async` methods of
`CompletableFuture` that get no executor. By default its parallelism is the number of processors minus one. Its workers
are daemon threads, and `shutdown()` has no effect on it. Blocking calls in the common pool take threads away from all
other users.

## 10. CompletableFuture

### Starting and combining

A `CompletableFuture<T>` is a `Future` to which further steps can be attached, so that no thread has to wait in `get()`.
`supplyAsync(supplier)` starts a task with a result, and `runAsync(runnable)` starts one without a result. Without an
executor as the second argument, both normally use the common fork/join pool. Its threads are daemon threads, so the
program may end before the task is finished if nobody waits for it.

| Method | Function it takes | Use |
|---|---|---|
| `thenApply` | `T -> U` | transform the result |
| `thenAccept` | `T -> void` | use the result, return nothing |
| `thenRun` | no argument | run something after it, without the result |
| `thenCompose` | `T -> CompletionStage<U>` | start a second asynchronous step |
| `thenCombine` | `(T, U) -> V` | join the results of two independent futures |

`thenApply` and `thenCompose` relate like `map` and `flatMap`. If the function itself returns a `CompletableFuture`,
`thenApply` produces a nested `CompletableFuture<CompletableFuture<U>>`, and `thenCompose` gives a flat
`CompletableFuture<U>`. In the example a user name is loaded, then the number of orders of this user, and an
independent discount is combined at the end.

```java
CompletableFuture<Integer> orders = CompletableFuture
        .supplyAsync(() -> "ana")
        .thenCompose(name -> CompletableFuture.supplyAsync(() -> name.length() * 10));
CompletableFuture<Integer> discount = CompletableFuture.supplyAsync(() -> 5);
System.out.println(orders.thenCombine(discount, (o, d) -> o - d).join());
```
```output
25
```

A step added with `thenApply` runs either in the thread that completes the previous step or, if that step is already
complete, in the thread that calls `thenApply`. A step added with `thenApplyAsync` is always handed to an executor: the
common pool, or the executor passed as the second argument. Blocking steps should use their own executor.

### Waiting for several futures

`CompletableFuture.allOf(a, b, c)` returns a `CompletableFuture<Void>` that completes when all given futures are
complete. It does not contain the results; they have to be read from the single futures, where `join()` then returns
immediately. `anyOf(a, b, c)` completes with the result of the first future that completes, or with its exception, and
has the type `CompletableFuture<Object>`.

### get and join

`get()` and `join()` both wait for the result of a `CompletableFuture` and differ in their exceptions. `get()` is declared
with the checked exceptions `InterruptedException` and `ExecutionException`. `join()` declares no checked exception and
wraps a failure in the unchecked `CompletionException`. In both cases `getCause()` returns the original exception.

### Handling errors

If a step of a chain fails, the following `thenApply`, `thenAccept` and `thenCompose` steps are skipped. The exception
travels along the chain to the first step that handles errors:

- `exceptionally(ex -> value)` is called only after a failure and returns a replacement value.
- `handle((result, ex) -> value)` is always called and returns a new result. One of its two arguments is `null`; after a
  success with the result `null`, both are.
- `whenComplete((result, ex) -> ...)` is always called, but it returns no new result. After it, a failure is still a
  failure.

In the example the first step fails, `thenApply` is skipped, and `exceptionally` returns -1. The exception that arrives
there is a `CompletionException` around the original one, so the code prints its cause.

```java
int result = CompletableFuture.supplyAsync(() -> Integer.parseInt("12x"))
        .thenApply(n -> n * 2)
        .exceptionally(ex -> {
            System.out.println(ex.getCause().getClass().getSimpleName());
            return -1;
        })
        .join();
System.out.println(result);
```
```output
NumberFormatException
-1
```

### Time limits, cancelling and completing by hand

`orTimeout(2, TimeUnit.SECONDS)` completes the future with a `TimeoutException` if it has no result by then.
`completeOnTimeout("default", 2, TimeUnit.SECONDS)` completes it with a replacement value. Both methods exist since
Java 9.

`cancel(true)` on a `CompletableFuture` does **not** interrupt the running task. The future is completed with a
`CancellationException`, and the argument has no effect. This is an important difference to the `Future` that
`ExecutorService.submit` returns.

A `CompletableFuture` can also be created with `new CompletableFuture<>()` and completed by any thread with
`complete(value)` or `completeExceptionally(ex)`. This connects code with callbacks to a chain. Only the first completion
counts: a second call of `complete` returns `false` and changes nothing.

## 11. Latches, barriers and semaphores

### CountDownLatch

A `CountDownLatch` starts with a count. `countDown()` lowers it by one, and `await()` blocks until it is zero. It is
used to wait for a number of events, for example until three services have started. The count cannot be reset: once a
latch is open it stays open, and later `await()` calls return at once.

A latch counts calls, not threads, so one thread may call `countDown()` several times. A worker should call it in a
`finally` block; otherwise an exception would leave the waiting thread blocked forever.

### CyclicBarrier

A `CyclicBarrier` lets a fixed number of threads wait **for each other**. Each thread calls `await()`, and all of them
continue when the last one has arrived. After that the barrier can be used again for the next round, which is why it is
called cyclic. An optional action, given to the constructor, runs once per round in the last thread that arrives, before
the others are released.

In the example two threads work in two rounds. The barrier action runs after each round, so "round done" is printed
exactly twice.

```java
CyclicBarrier barrier = new CyclicBarrier(2, () -> System.out.println("round done"));
Callable<Void> worker = () -> {
    for (int round = 0; round < 2; round++) barrier.await();
    return null;
};
try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
    pool.invokeAll(List.of(worker, worker));
}
```
```output
round done
round done
```

If one waiting thread is interrupted or its time limit runs out, the barrier is **broken**. All other waiting threads get
a `BrokenBarrierException`, and so does every later call of `await()` until `reset()` is called.

A `CountDownLatch` and a `CyclicBarrier` differ in who waits for what. A latch waits for events and can be used once, and
often only one thread waits. In a barrier all threads of the group wait for each other, and it can be used again.

### Semaphore

A `Semaphore` manages a number of permits. `acquire()` takes one and waits if none is left, and `release()` gives one
back. It limits how many threads use something at the same time, for example ten connections. `tryAcquire()` returns
`false` at once when no permit is free. `new Semaphore(10, true)` creates a fair semaphore that serves waiting threads in
the order of their arrival; the default is unfair.

Permits have no owner. A thread may release a permit that another thread acquired, and `release()` without an earlier
`acquire()` **increases** the number of permits above the start value. The example starts with two permits. The third
`tryAcquire()` fails, and after three releases there are three permits.

```java
Semaphore s = new Semaphore(2);
System.out.println(s.tryAcquire() + " " + s.tryAcquire() + " " + s.tryAcquire());
s.release(3);
System.out.println(s.availablePermits());
```
```output
true true false
3
```

## 12. Concurrent collections and blocking queues

### Synchronized wrappers and concurrent collections

`ArrayList`, `HashMap` and most other classes of `java.util` are not thread-safe. `Collections.synchronizedMap(map)`
returns a wrapper with one lock for all methods. Single calls are then safe, but only one thread at a time can work with
the map, and iterating needs an additional `synchronized` block on the wrapper object.

The concurrent collections in `java.util.concurrent` are built for many threads. Their iterators never throw a
`ConcurrentModificationException`. Most of them are **weakly consistent**: they may or may not show changes that were
made after the iterator was created.

### ConcurrentHashMap

A `ConcurrentHashMap` allows reads without locking, and a write locks only one bin of the table. Threads that write to
different bins don't block each other. The older `Hashtable` locks the whole map for each call. `size()` of a
`ConcurrentHashMap` is only an estimate while other threads are writing, so it must not control the program logic.

`ConcurrentHashMap` accepts neither `null` keys nor `null` values and throws a `NullPointerException`, while `HashMap`
allows both. With `null` values, `get(key)` could not tell "no entry" from "the value is null", and a second check with
`containsKey` could already be wrong because another thread changed the map.

Single methods are atomic, but two calls in a row are not. `if (!map.containsKey(k)) map.put(k, 1)` is still a race
condition with a `ConcurrentHashMap`. The methods `putIfAbsent`, `computeIfAbsent`, `compute`, `merge` and
`replace(key, oldValue, newValue)` do such a combination in one atomic step. In the example four tasks count 1,000 words
each with `merge`, and no increment is lost.

```java
Map<String, Integer> counts = new ConcurrentHashMap<>();
try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
    for (int t = 0; t < 4; t++)
        pool.execute(() -> {
            for (int i = 0; i < 1_000; i++) counts.merge("word", 1, Integer::sum);
        });
}
System.out.println(counts);
```
```output
{word=4000}
```

If several threads call `computeIfAbsent` of a `ConcurrentHashMap` for the same missing key at the same time, only one of
them runs the function, and the others wait for its result. The function should be short, and it must not change the same
map. An inner update that the map detects ends with an `IllegalStateException` with the message "Recursive update".

`ConcurrentHashMap.newKeySet()` creates a thread-safe `Set`, because there is no class `ConcurrentHashSet`. If sorted keys
are needed, `ConcurrentSkipListMap` is the concurrent counterpart of `TreeMap`.

### CopyOnWriteArrayList

A `CopyOnWriteArrayList` copies its whole array for every change. Reading needs no lock and is fast, but each `add` has a
cost proportional to the size. It fits lists that are read very often and changed rarely, such as a list of listeners.

An iterator of a `CopyOnWriteArrayList` works on the **snapshot** of the array from the moment when it was created. In the
example each step of the loop adds an element, but the loop still runs only twice. With an `ArrayList` the same loop would
throw a `ConcurrentModificationException`. The iterator does not support `remove()` and throws an
`UnsupportedOperationException`.

```java
List<String> list = new CopyOnWriteArrayList<>(List.of("a", "b"));
for (String s : list) list.add(s + s);
System.out.println(list);
```
```output
[a, b, aa, bb]
```

### BlockingQueue

A `BlockingQueue` connects **producers**, which insert elements, with **consumers**, which take them out. `put` waits
while a bounded queue is full, and `take` waits while a queue is empty. The interface has four groups of methods, which
differ in what they do when the operation is not possible right now:

| Operation | Throws an exception | Returns a special value | Blocks | Waits for a limited time |
|---|---|---|---|---|
| Insert | `add(e)` | `offer(e)` returns `false` | `put(e)` | `offer(e, time, unit)` |
| Remove | `remove()` | `poll()` returns `null` | `take()` | `poll(time, unit)` |
| Look at the head | `element()` | `peek()` returns `null` | none | none |

On a full `ArrayBlockingQueue`, `add` throws an `IllegalStateException` with the message "Queue full". On an empty queue,
`remove()` and `element()` throw a `NoSuchElementException`. A `BlockingQueue` does not accept `null`, because `poll()`
uses `null` as the sign for an empty queue.

A consumer in an endless loop needs a sign that no more elements will come. A common solution is a **poison pill**: the
producer puts a special value, such as -1, into the queue, and the consumer stops when it takes this value. With several
consumers, each one needs its own marker, because a marker can be taken only once.

### Choosing a queue

- `ArrayBlockingQueue` always has a fixed capacity, which the constructor requires.
- `LinkedBlockingQueue` has an optional capacity. Without one it is `Integer.MAX_VALUE`, so in practice unbounded.
- `PriorityBlockingQueue` is unbounded and returns the smallest element first. `put` never blocks.
- `SynchronousQueue` has no capacity at all. Each `put` waits until another thread calls `take`.
- `ConcurrentLinkedQueue` is thread-safe and unbounded, but not a `BlockingQueue`: `poll()` returns `null` at once when it
  is empty.

## 13. Virtual threads

### What they are

**Virtual threads** are threads that the JVM manages instead of the operating system. They became a final feature in
Java 21. A virtual thread is a normal instance of `Thread`, and code that uses `sleep`, locks or blocking input and
output works without changes. Creating one is cheap, so a program can have hundreds of thousands of them.

A virtual thread needs a platform thread to run code. This platform thread is its **carrier**. When a virtual thread
blocks, for example in `Thread.sleep` or while it reads from a socket, it is **unmounted**: its stack is saved on the
heap, and the carrier runs another virtual thread. Later it continues, possibly on a different carrier. The carriers are
the workers of a special `ForkJoinPool`, which is not the common pool. Their number is by default the number of available
processors.

There are three usual ways to create virtual threads: `Thread.startVirtualThread(task)`, the builder
`Thread.ofVirtual().name("v1").start(task)`, and `Executors.newVirtualThreadPerTaskExecutor()`. The example starts 10,000
tasks that all sleep for 50 milliseconds. With virtual threads they sleep at the same time. A fixed pool of 100 platform
threads would need at least five seconds for this work.

```java
AtomicInteger done = new AtomicInteger();
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int i = 0; i < 10_000; i++)
        executor.submit(() -> {
            Thread.sleep(50);
            return done.incrementAndGet();
        });
}
System.out.println(done.get());
```
```output
10000
```

### Differences to platform threads

| | Platform thread | Virtual thread |
|---|---|---|
| Managed by | the operating system | the JVM |
| Stack | memory reserved by the operating system | on the heap, grows and shrinks |
| Daemon | can be chosen | always, cannot be changed |
| Priority | 1 to 10 | always 5, `setPriority` has no effect |
| Default name | `Thread-0`, `Thread-1`, ... | empty string |
| Put into a pool | usual | not useful |

Because virtual threads are always daemon threads, a `main` method that starts a virtual thread and then ends must wait
for it with `join()` or an executor. `setDaemon(false)` on a virtual thread throws an `IllegalArgumentException`.

### When virtual threads help

Virtual threads increase **throughput** when many tasks spend most of their time waiting, for example for a database or
another service. They don't make code run faster. A task that only computes occupies its carrier all the time. In Java 21
the scheduler does not take the processor away from such a virtual thread after a time slice, so long computations belong
in a pool of platform threads with about one thread per processor.

Virtual threads should not be pooled, because they are cheap: one new virtual thread per task is the intended use. If a
pool was used to limit the access to a resource, for example to 20 database connections, a `Semaphore` with 20 permits
does this job.

### Pinning in Java 21

A virtual thread is **pinned** when it cannot be unmounted from its carrier during a blocking operation. In Java 21 this
happens in two situations:

- The virtual thread blocks while it is inside a `synchronized` block or method.
- The virtual thread blocks while a native method or a foreign function is on its stack.

Pinning does not make a program wrong, but the carrier is blocked too and cannot run other virtual threads. A small test
on Java 21 shows the effect: 200 virtual threads on 4 carriers each sleep 100 milliseconds. With `Thread.sleep` inside a
`synchronized` block the test takes about 5 seconds, and with a `ReentrantLock` instead about 0.1 seconds. Each task uses
its own lock object in both cases.

On Java 21 long blocking operations that happen often are therefore better protected with a `ReentrantLock`. Short
`synchronized` blocks that only change fields in memory don't need to be replaced. Later Java versions changed this:
since Java 24 `synchronized` no longer pins a virtual thread in nearly all cases.

The method `Object.wait()` pins its carrier in Java 21 as well, but the scheduler makes up for it by adding another
carrier for a while, up to a limit of 256 carriers by default. The system property
`jdk.virtualThreadScheduler.parallelism` sets the normal number of carriers.

The option `-Djdk.tracePinnedThreads=full` of Java 21 prints a stack trace when a virtual thread blocks while it is
pinned. JDK Flight Recorder has the event `jdk.VirtualThreadPinned`, which by default is recorded when the pinning lasts
longer than 20 milliseconds.

### Looking at virtual threads

A thread dump with `jstack` is made for platform threads and does not list all virtual threads. The command
`jcmd <pid> Thread.dump_to_file -format=json threads.json` writes a dump that contains them.

Structured concurrency (`StructuredTaskScope`) and scoped values (`ScopedValue`) are related features, but in Java 21 they
are only **preview** features and need `--enable-preview`.

## 14. ThreadLocal and thread-safe design

### ThreadLocal

A `ThreadLocal<T>` holds a separate value for each thread. Typical uses are data of the current request, such as the user
id, and objects that are not thread-safe but expensive to create. `ThreadLocal.withInitial(supplier)` sets how the first
value of each thread is made. Without an initial value `get()` returns `null`.

In the example the main thread sets 5. The other thread does not see this value and gets its own start value 0.

```java
ThreadLocal<Integer> level = ThreadLocal.withInitial(() -> 0);
level.set(5);
Thread t = new Thread(() -> System.out.println("other: " + level.get()));
t.start();
t.join();
System.out.println("main: " + level.get());
level.remove();
System.out.println("after remove: " + level.get());
```
```output
other: 0
main: 5
after remove: 0
```

In a thread pool a `ThreadLocal` needs care. The threads live on after a task, so the value stays there. The next task on
the same thread can read the data of another user, and the objects cannot be garbage collected. The value has to be
removed with `remove()` in a `finally` block at the end of the task.

Virtual threads support `ThreadLocal`, but it is a bad idea to cache expensive objects there: with one new thread per
task, nothing is ever reused. `InheritableThreadLocal` copies the values of the parent when a new thread is created, so
it does not help with the reused threads of a pool.

### Ways to make a class thread-safe

A class is **thread-safe** if it behaves correctly when several threads use it at the same time, without extra
synchronization in the calling code. The simplest designs avoid the problem and don't use locks:

1. **No shared state.** An object without fields, or a method that uses only its parameters and local variables.
2. **Immutable objects.** If the state never changes after the constructor, no thread can see it half-changed.
3. **Confinement.** Only one thread ever uses the object, for example because it is created and used inside one task.
4. **Existing classes**, such as `ConcurrentHashMap`, `AtomicLong` or `BlockingQueue`, hold the shared part.
5. **Locks.** One lock guards all mutable fields that belong together, in every method that reads or writes them.

### Thread-safe parts don't make a thread-safe whole

A class can use only thread-safe fields and still be wrong, if a rule connects several of them. Take a class with two
`AtomicInteger` fields `low` and `high` that should keep `low <= high`. A method `setLow` that first checks `high.get()`
and then calls `low.set(value)` is not thread-safe, because another thread can change `high` between the two steps. The
two values need one common lock, or one immutable record `Range(low, high)` in an `AtomicReference`, which is replaced as
a whole with `updateAndGet`.

### Letting internal state escape

A `synchronized` getter that returns an internal mutable list protects nothing, because the caller can read or change the
list later without the lock. The getter should return a copy, such as `List.copyOf(items)`, made inside the
`synchronized` method. A view from `Collections.unmodifiableList(items)` is not enough, because it still shows the changes
that other threads make to the original list.