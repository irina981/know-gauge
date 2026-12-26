---
title: Collections
pdf: Java Guide - 07 Collections.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Collections

The Java Collections Framework is the part of the `java.util` package that stores groups of objects: lists, sets,
queues and maps. This chapter describes the interfaces, how the common implementations work inside, what each
operation costs, and the mistakes that programmers make most often.

**In this chapter:**

- The collections framework
- Lists: ArrayList and LinkedList
- Inside HashMap
- Working with maps
- LinkedHashMap and access order
- TreeMap, TreeSet and navigation
- Sets, equality and mutable elements
- Queues, deques and priority queues
- Sequenced collections
- Iterators and changes during iteration
- Sorting with Comparable and Comparator
- Unmodifiable, immutable and fixed-size collections
- Views and the Collections class
- Cost of operations and choosing a collection

## 1. The collections framework

### The main interfaces

The root interface of lists, sets and queues is `Collection<E>`, which extends `Iterable<E>`. Every `Iterable` can
be used in the enhanced `for` loop. `Collection` declares the operations that all of them share, such as `add`,
`remove`, `contains`, `size`, `isEmpty`, `addAll`, `removeIf` and `iterator`.

| Interface | What it promises | Common implementations |
|---|---|---|
| `List` | A sequence with positions, duplicates allowed | `ArrayList`, `LinkedList` |
| `Set` | No duplicate elements | `HashSet`, `LinkedHashSet`, `TreeSet` |
| `Queue` | Elements wait to be processed, one is the head | `PriorityQueue`, `ArrayDeque` |
| `Deque` | A queue that can be used at both ends | `ArrayDeque`, `LinkedList` |
| `Map` | Keys mapped to values, each key once | `HashMap`, `LinkedHashMap`, `TreeMap` |

`Map<K, V>` belongs to the collections framework, but the `Map` interface does not extend `Collection` or
`Iterable`. For that reason a map cannot be used directly in an enhanced `for` loop. A program loops over one of
the three views of a map instead: `keySet()`, `values()` or `entrySet()`. The next example does not compile,
because a `Map` is not an `Iterable`.

```java error
Map<String, Integer> ages = new HashMap<>();
for (var entry : ages) {
    System.out.println(entry);
}
```

The names `Collection` and `Collections` are easy to confuse. `Collection` is an interface that lists, sets and
queues implement. `Collections`, with an "s" at the end, is a utility class with only static methods, for example
`Collections.reverse(list)` and `Collections.max(collection)`. The `Collections` class cannot be instantiated.

### Declaring variables with the interface type

A variable, parameter or return value is normally declared with an interface type, such as `List<String>`, and only
the constructor call names the implementation. The implementation can then be replaced in one place. The class type
is needed only for methods that the interface does not have: `ensureCapacity` and `trimToSize`, for example, exist
in `ArrayList` but not in `List`, so calling them on a variable of type `List` does not compile.

### Optional operations

The collection interfaces contain methods that an implementation is allowed not to support. The documentation calls
them optional operations. A collection that does not support such an operation throws an
`UnsupportedOperationException` at run time; the compiler gives no warning. The list returned by `List.of` has the
methods `add`, `set` and `remove`, because every `List` has them, but calling one of them throws. The example
compiles and ends with that exception.

```java throws
List<String> colors = List.of("red", "green");
colors.add("blue");      // UnsupportedOperationException
```

### Return values of add and remove

`Collection.add` returns a `boolean` that says whether the collection changed. `List.add` always returns `true`,
because a list accepts duplicates. `Set.add` returns `false` if an equal element is already there, and the set
keeps the old element. `Collection.remove(Object)` returns `true` if an element was removed, and it removes only
one occurrence.

```java
List<String> list = new ArrayList<>();
Set<String> set = new HashSet<>();
System.out.println(list.add("a") + " " + list.add("a"));
System.out.println(set.add("a") + " " + set.add("a"));
System.out.println(list.remove("a") + " " + list + " " + list.remove("z"));
```

```output
true true
true false
true [a] false
```

### Copy constructors and bulk operations

By convention every general-purpose collection class has a constructor without parameters and a constructor that
takes another collection and copies its elements. `new ArrayList<>(set)` creates a list with the elements of the
set, and `new TreeSet<>(list)` creates a sorted set without the duplicates of the list. The copy is shallow: both
collections refer to the same element objects, but adding to one does not change the other.

The bulk operations of `Collection` take another collection. `addAll` adds every element of the argument,
`removeAll` removes every element that the argument contains, and `retainAll` keeps only the elements that the
argument contains. Each of the three returns `true` if the collection changed. `containsAll` changes nothing and
only answers whether all elements of the argument are present.

```java
List<Integer> numbers = new ArrayList<>(List.of(1, 2, 2, 3, 4));
System.out.println(numbers.removeAll(List.of(2, 9)) + " " + numbers);
System.out.println(numbers.retainAll(List.of(1, 3, 4)) + " " + numbers);
```

```output
true [1, 3, 4]
false [1, 3, 4]
```

`removeAll(List.of(2, 9))` removes both occurrences of 2, unlike `remove(Object)`, which removes only the first
one. The second call returns `false`, because `retainAll` found nothing to remove.

## 2. Lists: ArrayList and LinkedList

### How ArrayList stores elements

An `ArrayList` keeps its elements in an array. The size of an `ArrayList` is the number of elements it holds, and
its capacity is the length of the array behind it. When an element is added and the array is full, the `ArrayList`
creates a larger array and copies the elements. In OpenJDK the new array is about 1.5 times as long as the old one.
The specification does not fix the factor; it only promises that adding at the end takes amortized constant time.

In OpenJDK, `new ArrayList<>()` starts with a shared empty array, and the first added element creates an array for
10 elements. `new ArrayList<>(500)` creates an array for 500 elements immediately, which avoids copying when the
number of elements is known. Removing elements never makes the array shorter; `trimToSize()` does that.

The constructor argument of `new ArrayList<>(3)` is a capacity and not a size. The new list is empty, so the call
`set(0, "x")` in the next example throws an `IndexOutOfBoundsException` with the message `Index 0 out of bounds for
length 0`.

```java throws
List<String> list = new ArrayList<>(3);
System.out.println(list.size());     // 0
list.set(0, "x");                    // IndexOutOfBoundsException
```

### Positions: get, set and add

`List.set(index, element)` replaces the element at an existing position and returns the old element.
`List.add(index, element)` inserts an element and moves the following ones one position to the right. For `get`,
`set` and `remove` the index has to be from 0 to `size() - 1`. For `add` the index may also be equal to `size()`,
which adds at the end.

```java
List<String> list = new ArrayList<>(List.of("a", "b", "c"));
System.out.println(list.set(1, "B"));
list.add(3, "d");        // the index equal to size() is allowed
list.add(0, "start");
System.out.println(list);
```

```output
b
[start, a, B, c, d]
```

### How LinkedList stores elements

A `LinkedList` is a doubly linked list. Every element sits in its own node object, which also refers to the
previous and to the next node. Adding or removing at either end takes constant time. `get(index)` has to walk from
node to node, starting at the end that is closer to the index, so it takes linear time. `LinkedList` implements
both `List` and `Deque`, and it allows `null` elements.

Inserting in the middle of a `LinkedList` is often called fast, but this is only half true. Changing the links
takes constant time, but `add(index, element)` first has to find the node, which takes linear time. An `ArrayList`
has to move the elements behind the position, which is one fast array copy. In practice `ArrayList` is usually
faster even here, because its references lie next to each other in memory. A `LinkedList` gains only when an
iterator is already at the position.

A loop that calls `get(i)` for every index of a `LinkedList` needs quadratic time in total, because each call
starts to walk again. The enhanced `for` loop uses an iterator, which remembers its node, and needs only linear
time. `ArrayList` implements the marker interface `RandomAccess`, which says that access by index is fast;
`LinkedList` does not.

### remove(int) and remove(Object)

The `List` interface has two methods with the name `remove`. `remove(int index)` removes the element at a position
and returns this element. `remove(Object o)` removes the first element that is equal to the argument and returns a
`boolean`. In a `List<Integer>` a call with an `int` value always chooses the index version, because the compiler
prefers a method that needs no boxing.

```java
List<Integer> numbers = new ArrayList<>(List.of(5, 1, 7, 2));
Integer byIndex = numbers.remove(1);
boolean byValue = numbers.remove(Integer.valueOf(7));
System.out.println(byIndex + " " + byValue + " " + numbers);
```

```output
1 true [5, 2]
```

In the example `remove(1)` removes the element at index 1, which happens to be the value 1. `Integer.valueOf(7)`
makes the argument an object, so the value 7 is removed. A plain `numbers.remove(7)` would throw an
`IndexOutOfBoundsException`, because the list has no position 7.

> Common mistake: calling `remove(id)` on a `List<Integer>` of ids to delete one id. The `int` is taken as a
> position. Write `remove(Integer.valueOf(id))` or `remove((Object) id)`.

### Searching and comparing lists

`contains`, `indexOf` and `lastIndexOf` compare with `equals` and need linear time in both `ArrayList` and
`LinkedList`. `indexOf` returns the first position of an equal element or -1 if there is none. If the element class
does not override `equals`, only the same object is found.

Two lists are equal if they have the same size and equal elements in the same order. The implementation does not
matter: an `ArrayList` can be equal to a `LinkedList` or to a list from `List.of`. A list is never equal to a set,
even if both contain the same elements.

### Lists and arrays

`toArray()` without an argument returns an `Object[]`, whatever the element type of the list is. `toArray(new
String[0])` returns a `String[]`. If the array passed to `toArray` is too small, a new array of the same type is
created, so an array of length 0 is enough. Since Java 11 an array constructor can be passed too:
`list.toArray(String[]::new)`.

## 3. Inside HashMap

### Buckets and the hash

A `HashMap` stores its entries in an array of buckets, also called the table. The hash code of the key decides
which bucket an entry goes into, and `equals` decides which entry of the bucket has the key. A lookup therefore
calls `hashCode()` of the key first and then compares it only with the keys of one bucket. With well spread hash
codes, `get` and `put` take constant time on average.

In OpenJDK the length of the table is always a power of two. The bucket index is computed as `(n - 1) & hash`,
where `n` is the table length. Because only the low bits of the hash are used, `HashMap` first mixes the high bits
into the low ones with `h ^ (h >>> 16)`. The keys 1, 17 and 33 land in the same bucket of a table with 16 buckets:

```java
int n = 16;
for (Integer key : List.of(1, 17, 33, 34)) {
    int h = key.hashCode();
    int hash = h ^ (h >>> 16);
    System.out.println(key + " -> bucket " + ((n - 1) & hash));
}
```

```output
1 -> bucket 1
17 -> bucket 1
33 -> bucket 1
34 -> bucket 2
```

### Collisions

A collision happens when two different keys land in the same bucket of a `HashMap`. Both entries stay in the map;
they are linked with each other in the bucket. The strings "Aa" and "BB" have the same hash code, 2112, so they
always collide, but a `HashMap` still tells them apart with `equals`.

```java
System.out.println("Aa".hashCode() + " " + "BB".hashCode());
Map<String, Integer> map = new HashMap<>();
map.put("Aa", 1);
map.put("BB", 2);
System.out.println(map.size() + " " + map.get("Aa") + " " + map.get("BB"));
```

```output
2112 2112
2 1 2
```

A key class whose `hashCode()` always returns the same number is legal, but it puts all entries into one bucket.
The `HashMap` still gives correct answers and only becomes slow. A key class that overrides `equals` but not
`hashCode` is worse: two equal keys usually get different hash codes, and `get` with an equal key returns `null`
although the entry is there.

### Capacity, load factor and resizing

The capacity of a `HashMap` is the number of buckets, and the load factor says how full the table may get before it
grows. The defaults are a capacity of 16 and a load factor of 0.75. The product of both is the threshold: 16 * 0.75
= 12. When the number of entries becomes greater than the threshold, so with the 13th entry, the table is doubled
to 32 buckets and all entries are distributed again.

Resizing a `HashMap` never changes its content, only the length of the table. In OpenJDK every entry either stays
at its old bucket index or moves by exactly the old capacity, because one more bit of the hash is used. This is one
reason why the iteration order of a `HashMap` can change when it grows. A higher load factor saves memory but makes
buckets longer; a lower one makes lookups a little faster but wastes space.

The argument of `new HashMap<>(100)` is the initial capacity, and not the number of entries that fit without a
resize. OpenJDK rounds it up to the next power of two, 128, with a threshold of 96, so 100 entries still cause a
resize. Since Java 19 the static method `HashMap.newHashMap(100)` creates a map that can take 100 entries without
resizing. In OpenJDK the table of a `HashMap` is created only when the first entry is put.

### Long buckets become trees

Since Java 8, OpenJDK's `HashMap` turns a long bucket into a red-black tree. This happens when an entry is added to
a bucket that already holds 8 entries and the table has at least 64 buckets. If the table is smaller than 64, the
map is resized instead. When a resize splits a tree so that 6 or fewer entries remain in a part, this part becomes
a linked list again.

A tree bucket improves the worst case of a `HashMap` lookup from linear to logarithmic time. The tree is sorted by
hash code first. If hash codes are equal, the keys are compared with `compareTo`, but only if they are of the same
class and this class implements `Comparable` of itself. For colliding keys that are not `Comparable`, the lookup
can still be linear.

### Null keys and iteration order

A `HashMap` allows one `null` key and any number of `null` values. The hash of the `null` key is 0, so it is stored
in bucket 0. `Hashtable`, the old synchronized class from Java 1.0, allows neither `null` keys nor `null` values
and throws a `NullPointerException`.

The iteration order of a `HashMap` is not specified. It can differ between Java versions, and it can change when
entries are added. Small `Integer` keys often come out sorted, because the hash code of an `Integer` is its value,
but that is an accident of the implementation and not a guarantee. A program that needs an order uses a
`LinkedHashMap` or a `TreeMap`.

## 4. Working with maps

### put, get and containsKey

`Map.put(key, value)` returns the value that was stored under the key before, or `null` if there was none. When the
key is already present, only the value is replaced; a `HashMap` keeps the old key object. `Map.remove(key)` returns
the removed value or `null`.

`Map.get(key)` returns `null` in two different cases: the key is missing, or the key is there with a `null` value.
`containsKey(key)` tells these cases apart. `containsValue(value)` also exists, but in a `HashMap` it looks through
all entries and needs linear time, while `containsKey` takes constant time on average.

```java
Map<String, String> phones = new HashMap<>();
System.out.println(phones.put("Ana", null));
System.out.println(phones.put("Ana", "555"));
System.out.println(phones.put("Ana", "777"));
phones.put("Ben", null);
System.out.println(phones.get("Ben") + " " + phones.containsKey("Ben"));
System.out.println(phones.get("Cid") + " " + phones.containsKey("Cid"));
```

```output
null
null
555
null true
null false
```

Assigning the result of `Map.get` to a primitive variable is a trap. If the key is missing, `int count =
counts.get("x")` unboxes `null` and throws a `NullPointerException`. `counts.getOrDefault("x", 0)` avoids it.

### getOrDefault and putIfAbsent

`getOrDefault(key, fallback)` returns the fallback if the key is missing, and it does not store anything in the
map. If the key is present with a `null` value, `getOrDefault` returns `null` and not the fallback.

`putIfAbsent(key, value)` stores the value only if the key is missing or mapped to `null`. It returns the existing
value, or `null` if there was none, so a `null` result means that the new value was stored.

```java
Map<String, Integer> stock = new TreeMap<>();
System.out.println(stock.getOrDefault("pen", 0) + " " + stock);
System.out.println(stock.putIfAbsent("pen", 5) + " " + stock);
System.out.println(stock.putIfAbsent("pen", 9) + " " + stock);
```

```output
0 {}
null {pen=5}
5 {pen=5}
```

### computeIfAbsent for grouping

`computeIfAbsent(key, function)` returns the existing value, or it calls the function, stores the result and
returns it. In contrast to `putIfAbsent`, it returns the new value, and it creates the value only when it is
needed. This makes it the shortest way to fill a map of lists.

```java
Map<Character, List<String>> byLetter = new TreeMap<>();
for (String word : List.of("bean", "apple", "beet", "corn")) {
    byLetter.computeIfAbsent(word.charAt(0), k -> new ArrayList<>()).add(word);
}
System.out.println(byLetter);
```

```output
{a=[apple], b=[bean, beet], c=[corn]}
```

The call `putIfAbsent(key, new ArrayList<>()).add(word)` looks similar but fails: for a new key `putIfAbsent`
returns `null`, and calling `add` on it throws a `NullPointerException`. It would also create a new list for every
word, even when the key already has one.

If the function given to `computeIfAbsent` returns `null`, nothing is stored and the result is `null`. The function
must not change the same map. A `HashMap` detects many such changes and throws a `ConcurrentModificationException`.

### merge for counting

`merge(key, value, function)` stores the value if the key is missing or mapped to `null`. Otherwise it calls the
function with the old value and the given value, and stores the result. If the function returns `null`, the entry
is removed. `merge` returns the new value, or `null` if the entry was removed. Counting words needs only one line:

```java
Map<String, Integer> counts = new TreeMap<>();
for (String word : "to be or not to be".split(" ")) {
    counts.merge(word, 1, Integer::sum);
}
System.out.println(counts);
System.out.println(counts.merge("or", 1, (oldValue, one) -> null) + " " + counts);
```

```output
{be=2, not=1, or=1, to=2}
null {be=2, not=1, to=2}
```

The value argument of `merge` must not be `null`, otherwise a `NullPointerException` is thrown. The function is not
called for a new key: `merge("new", 1, Integer::sum)` stores 1 and not 0 + 1.

### compute, computeIfPresent and replace

`compute(key, function)` always calls the function, with the key and the old value, which is `null` for a missing
key. `computeIfPresent(key, function)` calls the function only if the key has a value that is not `null`. With both
methods, a function result of `null` removes the entry. `replace(key, value)` changes a value only if the key is
present, and it never adds an entry.

| Method | Key is missing | Key has a value | Returns |
|---|---|---|---|
| `put` | stores | overwrites | old value |
| `putIfAbsent` | stores | does nothing | old value |
| `computeIfAbsent` | calls the function, stores | does nothing | current value |
| `computeIfPresent` | does nothing | calls the function, stores | new value |
| `merge` | stores the given value | combines old and given value | new value |
| `replace` | does nothing | overwrites | old value |

### Iterating over entries

The best loop over keys and values together uses `entrySet()`. A loop over `keySet()` that calls `get(key)` each
time does one extra lookup per entry. `Map.Entry` has `getKey()`, `getValue()` and `setValue(value)`; `setValue` on
an entry from this loop writes through to the map.

```java
Map<String, Integer> prices = new TreeMap<>(Map.of("tea", 3, "cake", 4));
for (Map.Entry<String, Integer> entry : prices.entrySet()) {
    entry.setValue(entry.getValue() * 10);
}
prices.replaceAll((name, price) -> price + 1);
prices.forEach((name, price) -> System.out.println(name + " costs " + price));
```

```output
cake costs 41
tea costs 31
```

`Map.replaceAll` replaces each value with the result of a function of the key and the value. `Map.entry(k, v)`
creates a single entry that is unmodifiable and accepts no `null`; `new AbstractMap.SimpleEntry<>(k, v)` creates a
changeable one that accepts `null`.

## 5. LinkedHashMap and access order

### Insertion order

A `LinkedHashMap` is a `HashMap` whose entries are also linked in one list. Iterating over a `LinkedHashMap` gives
the entries in the order in which their keys were first inserted. Putting a new value for an existing key does not
move the entry. Removing the key and putting it again moves it to the end.

```java
Map<String, Integer> map = new LinkedHashMap<>();
map.put("z", 1);
map.put("a", 2);
map.put("z", 3);          // keeps its place
System.out.println(map);
map.remove("z");
map.put("z", 4);          // a new entry at the end
System.out.println(map);
```

```output
{z=3, a=2}
{a=2, z=4}
```

`get` and `put` of a `LinkedHashMap` take constant time on average, like those of a `HashMap`; the price is more
memory for the links. Iteration over a `LinkedHashMap` takes time proportional to the number of entries, while a
`HashMap` also has to visit its empty buckets. A `HashMap` with a very large capacity and few entries is therefore
slow to iterate.

### Access order and a simple LRU cache

The constructor `new LinkedHashMap<>(16, 0.75f, true)` creates a map in access order. In this mode every `get` or
`put` of an existing key moves its entry to the end, so the first entry is the one that was not used for the
longest time. `containsKey` does not count as an access and does not move anything.

After each insertion a `LinkedHashMap` calls its protected method `removeEldestEntry`. The default implementation
returns `false`. A subclass that returns `true` when the map is too big gets a cache that drops the least recently
used (LRU) entry. The cache in the next example holds at most two entries.

```java
class LruCache<K, V> extends LinkedHashMap<K, V> {
    LruCache() { super(16, 0.75f, true); }
    @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > 2;
    }
}
Map<String, Integer> cache = new LruCache<>();
cache.put("a", 1);
cache.put("b", 2);
cache.get("a");           // "b" is now the least recently used entry
cache.put("c", 3);
System.out.println(cache);
```

```output
{a=1, c=3}
```

Without the third constructor argument `true`, the same class would remove "a", because the oldest insertion would
count and not the last access. In access order even `get` is a structural modification, so calling `get` in a loop
over the key set of such a map can throw a `ConcurrentModificationException`.

## 6. TreeMap, TreeSet and navigation

### Sorted keys

A `TreeMap` keeps its entries sorted by key in a red-black tree. `get`, `put`, `remove` and `containsKey` take
logarithmic time, which is slower than the average constant time of a `HashMap`. A `TreeSet` is a sorted set that
uses a `TreeMap` inside. `TreeMap` implements `NavigableMap`, and `TreeSet` implements `NavigableSet`.

The order of a `TreeMap` comes from the keys themselves if they implement `Comparable`, or from a `Comparator`
passed to the constructor. If the keys are not `Comparable` and there is no comparator, the code compiles, but the
first `put` throws a `ClassCastException`. With natural ordering, a `null` key throws a `NullPointerException`;
`null` values are allowed.

```java throws
class Box { }
Set<Box> boxes = new TreeSet<>();
boxes.add(new Box());      // ClassCastException: Box is not Comparable
```

### Finding neighbours

Four methods of `NavigableSet` find the element next to a given value. `lower` returns the greatest element that is
strictly smaller, `floor` the greatest that is smaller or equal, `ceiling` the smallest that is greater or equal,
and `higher` the smallest that is strictly greater. All four return `null` if there is no such element, and the
value itself does not have to be in the set.

```java
NavigableSet<Integer> set = new TreeSet<>(List.of(10, 20, 30));
System.out.println(set.lower(20) + " " + set.floor(20) + " " + set.floor(25));
System.out.println(set.higher(20) + " " + set.ceiling(20) + " " + set.ceiling(31));
```

```output
10 20 20
30 20 null
```

`NavigableMap` has the same operations for keys, such as `floorKey` and `higherKey`, and for whole entries, such as
`floorEntry` and `ceilingEntry`. A typical use is a table of ranges. In the next example each key is the lowest
score of a grade, and `floorEntry` finds the right row for any score.

```java
var grades = new TreeMap<Integer, String>(Map.of(0, "F", 50, "C", 70, "B", 90, "A"));
System.out.println(grades.floorEntry(85).getValue());
System.out.println(grades.floorEntry(90).getValue());
System.out.println(grades.floorEntry(-1));
```

```output
B
A
null
```

### First, last and ranges

`first()` and `last()` of a `TreeSet` throw a `NoSuchElementException` if the set is empty. `pollFirst()` and
`pollLast()` remove the element they return, and they return `null` for an empty set. In a `TreeMap`, `firstKey()`
throws for an empty map, while `firstEntry()` returns `null`.

In a `TreeSet`, `headSet(to)` contains the elements smaller than `to`, `tailSet(from)` the elements greater than or
equal to `from`, and `subSet(from, to)` includes `from` and excludes `to`. Overloads with `boolean` arguments
change what is included. These sets are views of the original set and not copies. Adding an element outside the
range of the view throws an `IllegalArgumentException`.

```java
NavigableSet<Integer> set = new TreeSet<>(List.of(1, 3, 5, 7));
System.out.println(set.headSet(5) + " " + set.tailSet(5) + " " + set.subSet(1, 5));
System.out.println(set.headSet(5, true) + " " + set.descendingSet());
set.headSet(5).clear();
System.out.println(set);
```

```output
[1, 3] [5, 7] [1, 3]
[1, 3, 5] [7, 5, 3, 1]
[5, 7]
```

### The comparison decides about equality

A `TreeSet` and a `TreeMap` do not use `equals` or `hashCode` to find an element. Two elements are the same for
them if the comparison returns 0. With the comparator `String.CASE_INSENSITIVE_ORDER`, "Java" and "JAVA" are
duplicates, and the set keeps the first one. A `TreeSet` ordered by length would keep only one word of each length.

```java
Set<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
System.out.println(set.add("Java") + " " + set.add("JAVA") + " " + set);
List<BigDecimal> numbers = List.of(new BigDecimal("2.0"), new BigDecimal("2.00"));
Set<BigDecimal> tree = new TreeSet<>(numbers);
Set<BigDecimal> hash = new HashSet<>(numbers);
System.out.println(tree.size() + " " + hash.size());
```

```output
true false [Java]
1 2
```

`BigDecimal` shows the same effect without a comparator. Its `compareTo` treats 2.0 and 2.00 as the same, but its
`equals` also compares the scale and returns `false`. A `TreeSet` therefore holds one element and a `HashSet` two.
Such an order is called "not consistent with equals".

## 7. Sets, equality and mutable elements

### How HashSet works

A `HashSet` stores its elements as the keys of an internal `HashMap`; all keys share one dummy value object. So a
`HashSet` has the same default capacity, load factor and average constant time as a `HashMap`, and it allows one
`null` element. `LinkedHashSet` keeps the insertion order, and `TreeSet` keeps the elements sorted.

Adding objects of a class without `equals` and `hashCode` to a `HashSet` does not remove duplicates by content. Two
objects with the same field values are then different elements, because `Object.equals` compares only references.
Two equal records, in contrast, are one element, because the compiler creates `equals` and `hashCode` for every
record.

### Union, intersection and difference

The `Set` interface has no methods named union or intersection. A program uses the bulk operations on a copy:
`addAll` gives the union, `retainAll` the intersection and `removeAll` the difference. The copy matters, because
all three change the set they are called on.

```java
Set<Integer> a = Set.of(1, 2, 3);
Set<Integer> b = Set.of(2, 3, 4);
Set<Integer> union = new TreeSet<>(a);
union.addAll(b);
Set<Integer> intersection = new TreeSet<>(a);
intersection.retainAll(b);
Set<Integer> difference = new TreeSet<>(a);
difference.removeAll(b);
System.out.println(union + " " + intersection + " " + difference);
```

```output
[1, 2, 3, 4] [2, 3] [1]
```

Two sets are equal if they have the same size and each contains all elements of the other; the order does not
matter. A `HashSet` can be equal to a `TreeSet`. The hash code of a set is the sum of the hash codes of its
elements, so it does not depend on the order either.

### Changing an element that is already in the set

An object must not change in a way that affects `equals` or `hashCode` while it is an element of a `HashSet` or a
key of a `HashMap`. The collection stores the entry in the bucket for the old hash code and does not notice the
change. A later lookup uses the new hash code and normally does not find the object, although it is still there.

```java
Set<List<String>> set = new HashSet<>();
List<String> tags = new ArrayList<>(List.of("new"));
set.add(tags);
tags.add("sale");                          // changes tags.hashCode()
System.out.println(set.contains(tags) + " " + set.remove(tags) + " " + set.size());
System.out.println(set);
```

```output
false false 1
[[new, sale]]
```

The same rule holds for a `TreeSet` or `TreeMap` when the changed field is used by the comparison: the element then
sits at the wrong place in the tree. The fix is to use immutable keys such as `String`, `Integer`, enums or records
with immutable components, or to remove the object, change it and add it again.

### Special sets and maps

- `EnumSet` and `EnumMap` accept only the constants of one enum. They are based on bit vectors and arrays, are very
  fast, and iterate in the order of declaration.
- `IdentityHashMap` compares keys with `==` and not with `equals`, so two equal but different `String` objects are
  two keys.
- `WeakHashMap` refers to its keys weakly. An entry can disappear when nothing else refers to its key any more.
- `ConcurrentHashMap` and `CopyOnWriteArrayList` from `java.util.concurrent` are meant for use by several threads.

## 8. Queues, deques and priority queues

### Two groups of queue methods

A `Queue` has two methods for each basic operation. One reports a problem with an exception, the other with a
special return value. `remove()` and `element()` throw a `NoSuchElementException` if the queue is empty, while
`poll()` and `peek()` return `null`. `add` throws an `IllegalStateException` if a queue with limited capacity is
full, while `offer` returns `false`.

```java
Queue<String> queue = new ArrayDeque<>();
queue.offer("first");
queue.offer("second");
System.out.println(queue.peek() + " " + queue.poll());
System.out.println(queue.poll() + " " + queue.poll());
```

```output
first first
second null
```

### ArrayDeque

An `ArrayDeque` stores its elements in a circular array that grows when needed. Adding and removing at both ends
takes amortized constant time. An `ArrayDeque` does not accept `null` and throws a `NullPointerException`, because
`null` is the return value of `poll` for an empty queue. A `LinkedList` does accept `null`, so `poll()` returning
`null` is ambiguous there. `ArrayDeque` has no access by index.

An `ArrayDeque` is the recommended choice for both a stack and a queue. As a stack it is used with `push`, `pop`
and `peek`, which all work at the first element. `push(e)` is the same as `addFirst(e)` and `pop()` the same as
`removeFirst()`, so `pop()` on an empty deque throws a `NoSuchElementException`.

```java
Deque<Integer> stack = new ArrayDeque<>();
stack.push(1);
stack.push(2);
stack.push(3);
System.out.println(stack + " " + stack.pop() + " " + stack.peek());
Deque<Integer> line = new ArrayDeque<>(List.of(1, 2, 3));
System.out.println(line.pollLast() + " " + line.pollFirst() + " " + line);
```

```output
[3, 2, 1] 3 2
3 1 [2]
```

The old class `java.util.Stack` extends `Vector`. Its operations are synchronized, which costs time even in one
thread, and it inherits methods such as `add(0, x)` that break the idea of a stack. A `Stack` prints and iterates
from the bottom to the top, whereas an `ArrayDeque` used as a stack iterates from the top to the bottom.

### PriorityQueue

A `PriorityQueue` always gives out its smallest element first, according to the natural order or a `Comparator`. It
is a binary heap stored in an array. `offer` and `poll` take logarithmic time, `peek` takes constant time, and
`contains` and `remove(Object)` take linear time. `null` is not allowed. Elements that compare as equal come out in
an unspecified order.

```java
Queue<Integer> smallestFirst = new PriorityQueue<>(List.of(5, 1, 4));
Queue<Integer> greatestFirst = new PriorityQueue<>(Comparator.reverseOrder());
greatestFirst.addAll(List.of(5, 1, 4));
System.out.println(smallestFirst.poll() + " " + greatestFirst.poll());
while (!smallestFirst.isEmpty()) System.out.print(smallestFirst.poll() + " ");
```

```output
1 5
4 5 
```

Only the head of a `PriorityQueue` is guaranteed to be the smallest element. Iterating over a `PriorityQueue` or
printing it shows the internal heap array, which is usually not sorted. To get the elements in order, a program
calls `poll()` until the queue is empty, as in the loop of the example.

A `PriorityQueue` does not notice when the priority field of an element changes after it was added. The element
keeps its old place in the heap, and `poll()` may return a wrong element. The element has to be removed before the
change and added again after it.

## 9. Sequenced collections

### The three interfaces of Java 21

Java 21 added the interfaces `SequencedCollection`, `SequencedSet` and `SequencedMap` for collections with a
defined order. `List` and `Deque` extend `SequencedCollection`. `LinkedHashSet` and `TreeSet` are sequenced sets,
and `LinkedHashMap` and `TreeMap` are sequenced maps. `HashSet`, `HashMap` and `PriorityQueue` are not sequenced.

`SequencedCollection` declares `getFirst`, `getLast`, `removeFirst`, `removeLast`, `addFirst`, `addLast` and
`reversed`. Before Java 21 the last element of a list was read with `list.get(list.size() - 1)`, and a
`LinkedHashSet` had no direct way to read its last element at all. `getFirst()` and `getLast()` throw a
`NoSuchElementException` if the collection is empty, while `list.get(0)` throws an `IndexOutOfBoundsException`.

```java
List<String> list = new ArrayList<>(List.of("a", "b", "c"));
System.out.println(list.getFirst() + " " + list.getLast());
list.addFirst("start");
System.out.println(list.removeLast() + " " + list);
```

```output
a c
c [start, a, b]
```

### reversed is a view

The method `reversed()` of a sequenced collection does not copy anything. It returns a view with the opposite
order, and changes go through in both directions. `Collections.reverse(list)` is different: it returns nothing and
reorders the list itself.

```java
List<Integer> list = new ArrayList<>(List.of(1, 2, 3));
List<Integer> backwards = list.reversed();
list.add(4);
System.out.println(backwards);
backwards.add(0);          // the end of the view is the start of the list
System.out.println(list);
```

```output
[4, 3, 2, 1]
[0, 1, 2, 3, 4]
```

### Sequenced sets and maps

`addFirst` and `addLast` of a `LinkedHashSet` move an element that is already in the set to the requested end,
whereas a plain `add` leaves it where it is. In a `TreeSet` the order decides about the position, so `addFirst` and
`addLast` throw an `UnsupportedOperationException`.

`SequencedMap` has `firstEntry`, `lastEntry`, `pollFirstEntry`, `pollLastEntry`, `putFirst`, `putLast` and
`reversed`. `firstEntry()` returns `null` for an empty map and does not throw. The views in order are named
`sequencedKeySet()`, `sequencedValues()` and `sequencedEntrySet()`.

```java
LinkedHashSet<String> set = new LinkedHashSet<>(List.of("a", "b", "c"));
set.addLast("a");
System.out.println(set);
LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
map.put("x", 1);
map.putFirst("y", 2);
System.out.println(map + " " + map.lastEntry() + " " + map.reversed());
```

```output
[b, c, a]
{y=2, x=1} x=1 {x=1, y=2}
```

## 10. Iterators and changes during iteration

### The Iterator interface

An `Iterator` has the methods `hasNext()`, `next()` and `remove()`. `next()` throws a `NoSuchElementException` when
there are no more elements. `remove()` deletes the element that the last call of `next()` returned. Calling
`remove()` before the first `next()`, or twice after the same `next()`, throws an `IllegalStateException`. An
`Iterator` cannot be reset; a new loop needs a new iterator.

A `ListIterator`, which only lists offer, can do more. It moves in both directions with `next()` and `previous()`,
it replaces the last returned element with `set(e)`, and it inserts an element at the current position with
`add(e)`.

```java
List<String> list = new ArrayList<>(List.of("a", "b"));
ListIterator<String> it = list.listIterator();
while (it.hasNext()) {
    String s = it.next();
    it.set(s.toUpperCase());
    it.add("-");
}
System.out.println(list);
```

```output
[A, -, B, -]
```

### ConcurrentModificationException

The iterators of `ArrayList`, `HashMap` and most other classes in `java.util` are fail-fast. They remember a
counter of structural changes, and they throw a `ConcurrentModificationException` when the collection was changed
in another way than through the iterator itself. One thread is enough for this. The enhanced `for` loop uses an
iterator, so the next example compiles but throws.

```java throws
List<String> names = new ArrayList<>(List.of("Ana", "Ben", "Cid", "Dan"));
for (String name : names) {
    if (name.startsWith("A")) names.remove(name);   // the next call of next() throws
}
```

A structural modification adds or removes elements. `ArrayList.set` and `HashMap.put` with an existing key only
replace something, so they do not disturb an iterator. The check is made on a best-effort basis: the documentation
does not guarantee the exception, and a program must not rely on it.

A well-known gap of the check is the removal of the second-to-last element of an `ArrayList`. After the removal the
position of the iterator equals the new size, so `hasNext()` returns `false` and the loop ends without an
exception. The last element is silently skipped.

```java
List<String> names = new ArrayList<>(List.of("Ana", "Ben", "Cid"));
for (String name : names) {
    System.out.println("visit " + name);
    if (name.equals("Ben")) names.remove(name);
}
System.out.println(names);
```

```output
visit Ana
visit Ben
[Ana, Cid]
```

### Removing elements correctly

`removeIf(condition)` is the simplest way to remove elements from a collection while looking at each of them. It
returns `true` if something was removed. With an `ArrayList` it needs only linear time, while removing many
elements one by one takes quadratic time. A map has no `removeIf`, but its views do: `map.values().removeIf(v -> v
== 0)` removes the entries. An explicit iterator with `it.remove()` is the other safe way.

```java
Map<String, Integer> stock = new TreeMap<>(Map.of("pen", 0, "ink", 3, "cup", 1));
stock.values().removeIf(amount -> amount == 0);
Iterator<Integer> it = stock.values().iterator();
while (it.hasNext()) {
    if (it.next() == 1) it.remove();
}
System.out.println(stock);
```

```output
{ink=3}
```

A counting loop that removes by index throws no exception, but it skips elements. After `remove(i)` the next
element moves to position `i`, and then `i++` jumps over it. In the next example one of the two neighbouring values
2 survives. The loop is right if it runs backwards from `size() - 1` to 0.

```java
List<Integer> numbers = new ArrayList<>(List.of(1, 2, 2, 3));
for (int i = 0; i < numbers.size(); i++) {
    if (numbers.get(i) == 2) numbers.remove(i);
}
System.out.println(numbers);
```

```output
[1, 2, 3]
```

## 11. Sorting with Comparable and Comparator

### Comparable: the natural order

A class implements `Comparable<T>` to define its natural order with the method `compareTo(T other)`. The result is
negative if this object comes first, 0 if both are equal in the order, and positive if the other one comes first.
Only the sign counts, not the value. `String`, the wrapper classes, `BigDecimal`, `LocalDate` and all enums are
`Comparable`.

`Comparator<T>` is a separate object with the method `compare(T a, T b)`. A `Comparator` can sort objects of a
class that has no natural order or that cannot be changed, and there can be many comparators for one class.
`Comparable` belongs to the package `java.lang`, `Comparator` to `java.util`.

```java
record Version(int major, int minor) implements Comparable<Version> {
    public int compareTo(Version other) {
        int result = Integer.compare(major, other.major);
        return result != 0 ? result : Integer.compare(minor, other.minor);
    }
}
List<Version> versions = new ArrayList<>(List.of(new Version(2, 1), new Version(1, 9)));
Collections.sort(versions);
System.out.println(versions.getFirst());
```

```output
Version[major=1, minor=9]
```

`Collections.sort(list)` compiles only if the element type is `Comparable`. For other elements the overload with a
`Comparator` is needed. The following code does not compile.

```java error
record Task(String name) { }
List<Task> tasks = new ArrayList<>(List.of(new Task("b"), new Task("a")));
Collections.sort(tasks);
```

### Building comparators

`Comparator.comparing(keyFunction)` builds a comparator from a function that returns a `Comparable` key.
`thenComparing` adds a second criterion that is used only when the first comparison returns 0. `reversed()` turns
the order of the whole comparator built so far. `comparingInt`, `comparingLong` and `comparingDouble` avoid boxing.

```java
record Employee(String name, int age) { }
List<Employee> staff = new ArrayList<>(List.of(
        new Employee("Cid", 30), new Employee("Ana", 41), new Employee("Ben", 30)));
staff.sort(Comparator.comparingInt(Employee::age).thenComparing(Employee::name));
staff.forEach(e -> System.out.print(e.name() + " "));
staff.sort(Comparator.comparingInt(Employee::age)
        .thenComparing(Employee::name).reversed());
staff.forEach(e -> System.out.print(e.name() + " "));
```

```output
Ben Cid Ana Ana Cid Ben 
```

The second sort of the employees reverses both criteria, because `reversed()` stands at the end of the chain. To
sort only the age in descending order and the names in ascending order, `reversed()` has to come directly after the
first criterion: `Comparator.comparingInt(Employee::age).reversed().thenComparing(Employee::name)`.

`Comparator.naturalOrder()` and `Comparator.reverseOrder()` work for `Comparable` elements. Both throw a
`NullPointerException` for `null` elements. `Comparator.nullsFirst(comparator)` and
`Comparator.nullsLast(comparator)` accept `null` elements and put them at the start or at the end.

```java
List<String> names = Arrays.asList("Cid", null, "Ana");
names.sort(Comparator.nullsLast(Comparator.naturalOrder()));
System.out.println(names);
```

```output
[Ana, Cid, null]
```

### Rules and typical mistakes

`List.sort` and `Collections.sort` are stable: elements that compare as equal keep their relative order. A list
sorted by name and then by city is therefore sorted by name inside each city. Both methods change the list itself
and return nothing, so `var sorted = list.sort(null)` does not compile.

A comparison must be consistent. If a comes before b, then b must come after a, and the order must be transitive.
When the sort algorithm of OpenJDK notices a contradiction, it throws an `IllegalArgumentException` with the
message "Comparison method violates its general contract!". It does not always notice.

> Common mistake: comparing with a subtraction such as `(a, b) -> a - b`. For large values of different signs the
> subtraction overflows and the order is wrong. Use `Integer.compare(a, b)` or `Comparator.comparingInt`.

```java
Comparator<Integer> wrong = (a, b) -> a - b;
System.out.println(wrong.compare(Integer.MIN_VALUE, 1) > 0);
System.out.println(Integer.compare(Integer.MIN_VALUE, 1) > 0);
```

```output
true
false
```

The subtraction `Integer.MIN_VALUE - 1` overflows to `Integer.MAX_VALUE`. The wrong comparator therefore says that
the smallest `int` is greater than 1.

## 12. Unmodifiable, immutable and fixed-size collections

### List.of, Set.of and Map.of

`List.of`, `Set.of` and `Map.of` create unmodifiable collections. Every method that would change them throws an
`UnsupportedOperationException`. They do not allow `null`: `List.of("a", null)` throws a `NullPointerException`,
and even `List.of("a").contains(null)` does. `Set.of` with two equal elements and `Map.of` with two equal keys
throw an `IllegalArgumentException`.

```java throws
Set<String> letters = Set.of("a", "b", "a");    // IllegalArgumentException
```

`Map.of` has overloads for up to 10 key-value pairs. `Map.ofEntries(Map.entry(k, v), ...)` accepts any number. The
iteration order of `Set.of` and `Map.of` is unspecified, and OpenJDK deliberately varies it from one start of the
JVM to the next, so that programs do not depend on it. `List.of` keeps the order of its arguments.

### copyOf and unmodifiableList

`List.copyOf(collection)` makes an unmodifiable copy. Later changes of the original are not visible in it.
`Collections.unmodifiableList(list)` makes no copy but returns a read-only view: the view itself cannot be changed,
but changes of the original list show through.

```java
List<String> original = new ArrayList<>(List.of("a"));
List<String> view = Collections.unmodifiableList(original);
List<String> copy = List.copyOf(original);
original.add("b");
System.out.println(view + " " + copy);
```

```output
[a, b] [a]
```

`List.copyOf` throws a `NullPointerException` if the collection contains `null`, while
`Collections.unmodifiableList` accepts `null` elements. `Set.copyOf` accepts a list with duplicates and drops them,
in contrast to `Set.of`, which throws. If the argument of `List.copyOf` is already an unmodifiable list made by
`List.of`, OpenJDK generally returns the same object, because no copy is needed.

Unmodifiable does not mean deeply immutable. The collection cannot get other elements, but the elements themselves
can change if their class allows it. A `List.of(builder)` that holds a `StringBuilder` prints different text after
`builder.append("!")`.

### Arrays.asList

`Arrays.asList(array)` returns a list of fixed size that is backed by the array. `set` works and writes through to
the array, but `add` and `remove` throw an `UnsupportedOperationException`. `null` elements are allowed. Sorting
works, because it changes no size.

```java
String[] array = {"b", "a"};
List<String> list = Arrays.asList(array);
Collections.sort(list);
list.set(1, "z");
System.out.println(Arrays.toString(array));
```

```output
[a, z]
```

| Property | `new ArrayList<>(c)` | `List.of(...)` | `Arrays.asList(...)` | `unmodifiableList(l)` |
|---|---|---|---|---|
| `add`, `remove` | yes | throws | throws | throws |
| `set` | yes | throws | yes | throws |
| `null` elements | allowed | not allowed | allowed | allowed |
| Shows changes of the source | no | no | yes, of the array | yes |

`Arrays.asList` with an `int[]` does not create a list of numbers. An `int[]` is a single object, because a type
parameter cannot stand for a primitive type, so the result is a `List<int[]>` with one element. An `Integer[]`
works as expected.

```java
int[] primitives = {1, 2, 3};
Integer[] boxed = {1, 2, 3};
System.out.println(Arrays.asList(primitives).size() + " " + Arrays.asList(boxed).size());
```

```output
1 3
```

### Returning a collection from a method

A getter that returns an internal `ArrayList` directly lets every caller change the state of the object. Returning
`List.copyOf(items)` gives a snapshot, and returning `Collections.unmodifiableList(items)` gives a live read-only
view. A constructor that receives a list should copy it as well, because the caller may still hold a reference to
it. A method with nothing to return should give back an empty collection such as `List.of()` and not `null`.

## 13. Views and the Collections class

### subList

`list.subList(from, to)` returns a view of the positions `from` (included) to `to` (excluded). Changes in the view
change the list, so `list.subList(1, 3).clear()` deletes a range. After elements were added to or removed from the
original `ArrayList` directly, and not through the view, any use of the older `subList` view throws a
`ConcurrentModificationException`.

```java
List<Integer> list = new ArrayList<>(List.of(10, 20, 30, 40, 50));
list.subList(1, 3).clear();
System.out.println(list);
List<Integer> part = list.subList(0, 2);
part.set(0, 99);
System.out.println(list + " " + part);
```

```output
[10, 40, 50]
[99, 40, 50] [99, 40]
```

A small `subList` keeps the whole original list in memory, because the view refers to it. If only the part is
needed for a long time, `new ArrayList<>(list.subList(0, 2))` creates an independent copy.

### keySet, values and entrySet

`keySet()`, `values()` and `entrySet()` of a `HashMap` or `TreeMap` are views too. Removing a key from
`map.keySet()` removes the entry from the map, and `map.keySet().retainAll(allowed)` keeps only the allowed keys.
Adding is not supported: `map.keySet().add("x")` throws an `UnsupportedOperationException`, because there would be
no value for the key. `values()` is a `Collection` and not a `Set`, because several keys can have the same value.

```java
Map<String, Integer> map = new TreeMap<>(Map.of("a", 1, "b", 2, "c", 1));
map.keySet().remove("b");
System.out.println(map);
map.values().remove(1);       // removes only one entry with the value 1
System.out.println(map.size());
```

```output
{a=1, c=1}
1
```

### Helpers of the Collections class

- `Collections.max(c)` and `min(c)` find the greatest and the smallest element; for an empty collection they throw
  a `NoSuchElementException`.
- `Collections.frequency(c, o)` counts the elements equal to `o`, and `disjoint(a, b)` returns `true` if two
  collections have no common element.
- `Collections.shuffle(list)` reorders a list randomly, `swap(list, i, j)` exchanges two elements, and
  `rotate(list, n)` moves every element by `n` positions: rotating [1, 2, 3, 4, 5] by 2 gives [4, 5, 1, 2, 3].
- `Collections.nCopies(3, "x")` returns an immutable list with the same element three times.
- `Collections.addAll(c, a, b)` adds single elements to an existing collection.
- `Collections.synchronizedList(list)` returns a wrapper whose methods are synchronized; a loop over it still has
  to be synchronized by hand.

### Binary search

`Collections.binarySearch(list, key)` needs logarithmic time in an `ArrayList`, but the list must be sorted in
ascending order, otherwise the result is undefined. It returns the index of the key if it is found. If the key is
missing, the result is negative: `-(insertion point) - 1`. The insertion point is the index where the key would
have to be added.

```java
List<Integer> sorted = List.of(10, 20, 30);
System.out.println(Collections.binarySearch(sorted, 30));
System.out.println(Collections.binarySearch(sorted, 25));
System.out.println(Collections.binarySearch(sorted, 5));
```

```output
2
-3
-1
```

The key 25 would belong at index 2, so the result is -2 - 1 = -3. The extra 1 is needed because a key that belongs
at index 0 would otherwise give 0, which would look like a match at the first position.

## 14. Cost of operations and choosing a collection

### Time complexity

| Class | Add | `contains` or key lookup | Remove | Order when iterating |
|---|---|---|---|---|
| `ArrayList` | O(1) at the end, amortized | O(n) | O(n) | by position |
| `LinkedList` | O(1) at both ends | O(n) | O(1) at both ends | by position |
| `ArrayDeque` | O(1) at both ends, amortized | O(n) | O(1) at both ends | first to last |
| `PriorityQueue` | O(log n) | O(n) | O(log n) for the head | not sorted |
| `HashSet`, `HashMap` | O(1) on average | O(1) on average | O(1) on average | unspecified |
| `LinkedHashSet`, `LinkedHashMap` | O(1) on average | O(1) on average | O(1) on average | insertion order |
| `TreeSet`, `TreeMap` | O(log n) | O(log n) | O(log n) | sorted |

O(1) means that the time does not depend on the number of elements, O(log n) that it grows very slowly, and O(n)
that it grows in proportion. A `TreeSet` with one million elements needs at most about 40 comparisons for a lookup,
while `ArrayList.contains` needs up to one million.

A typical performance mistake is `list.contains(x)` inside a loop over another large list. With 100,000 elements in
both lists this can mean 10 billion comparisons. Copying one list into a `HashSet` first makes each check a
constant-time lookup, and the whole loop becomes linear.

### Which null values are allowed

`ArrayList`, `LinkedList`, `HashSet` and `LinkedHashSet` accept `null` elements. `HashMap` and `LinkedHashMap`
accept one `null` key and `null` values. `ArrayDeque`, `PriorityQueue`, `ConcurrentHashMap` and all collections
from the `of` and `copyOf` methods reject `null` with a `NullPointerException`. A `TreeMap` rejects `null` keys
with natural ordering, but a comparator such as `Comparator.nullsFirst` makes them possible.

### Choosing

- For a sequence of elements, `ArrayList` is the default choice.
- For a stack or a first-in-first-out queue, `ArrayDeque` is the right class.
- For unique elements, `HashSet`; if the order of insertion matters, `LinkedHashSet`; if they must stay sorted,
  `TreeSet`.
- For lookup by key, `HashMap`; for a predictable order, `LinkedHashMap`; for range queries such as "the next
  greater key", `TreeMap`.
- For repeatedly taking the smallest or most urgent element, `PriorityQueue`.
- For a constant collection that never changes, `List.of`, `Set.of` or `Map.of`.

Sorting an `ArrayList` once with `list.sort(...)` is usually cheaper than keeping a `TreeSet`, if all elements are
known before the first use. A `TreeSet` pays off when additions and ordered reads alternate, and a `TreeSet` also
drops duplicates, which a sorted list does not. The classes `Vector`, `Stack` and `Hashtable` are legacy classes;
new code uses `ArrayList`, `ArrayDeque` and `HashMap`.
