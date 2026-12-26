---
title: Files, Input/Output and Serialization
pdf: Java Guide - 12 Files and IO.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Files, Input/Output and Serialization

This chapter explains how Java programs read and write data: streams of bytes and characters, files and
directories, text encodings, channels and buffers, compressed files and object serialization.

**In this chapter:**

- Byte streams and character streams
- Decorators and buffering
- Closing and flushing
- Charsets when reading and writing
- Paths
- Reading and writing files with `Files`
- Copying, moving and deleting
- Directories, attributes and temporary files
- Large files and lazy streams
- Console, `Scanner` and `PrintStream`
- Channels and `ByteBuffer`
- Properties, resources and watching files
- ZIP, GZIP and safe paths
- Object serialization

## 1. Byte streams and character streams

### Four abstract classes

The package `java.io` has four abstract base classes. `InputStream` and `OutputStream` work with bytes. `Reader`
and `Writer` work with characters. Byte streams fit images, ZIP files and every format that isn't plain text.
Character streams fit text, because they translate between bytes and characters with a charset.

| Task | Bytes | Characters |
|---|---|---|
| Read (abstract class) | `InputStream` | `Reader` |
| Write (abstract class) | `OutputStream` | `Writer` |
| File | `FileInputStream`, `FileOutputStream` | `FileReader`, `FileWriter` |
| Memory | `ByteArrayInputStream`, `ByteArrayOutputStream` | `StringReader`, `StringWriter` |
| Buffer | `BufferedInputStream`, `BufferedOutputStream` | `BufferedReader`, `BufferedWriter` |

Two classes are the bridge between bytes and characters. An `InputStreamReader` is a `Reader` that decodes the
bytes of an `InputStream`. An `OutputStreamWriter` is a `Writer` that encodes characters into an `OutputStream`.

### What read() returns

`InputStream.read()` returns an `int`, not a `byte`. The value is 0 to 255 for a byte and -1 at the end of the
stream. With the type `byte` it would be impossible to tell the byte `0xFF` from the end, because `(byte) 0xFF` is
also -1.

```java
InputStream in = new ByteArrayInputStream(new byte[] {65, (byte) 0xFF});
System.out.println(in.read());
System.out.println(in.read());
System.out.println(in.read());
```

```output
65
255
-1
```

`Reader.read()` returns an `int` from 0 to 65535 for a character, and -1 at the end. The result needs a cast to
`char` before it is printed as a letter. The end of a stream is not an error: `read()` returns -1 and throws no
exception.

### Reading into an array

The method `read(byte[] buffer)` returns the number of bytes that it read, or -1 at the end. It may read fewer
bytes than the array can hold, even if more data follows later. This is normal for network connections. The rest of
the array keeps its old content, so only the first `n` bytes may be used.

```java
InputStream in = new ByteArrayInputStream("abcde".getBytes(StandardCharsets.UTF_8));
byte[] buffer = new byte[3];
int n;
while ((n = in.read(buffer)) != -1) {
    System.out.println(n + " " + new String(buffer, StandardCharsets.UTF_8)
            + " " + new String(buffer, 0, n, StandardCharsets.UTF_8));
}
```

```output
3 abc abc
2 dec de
```

In the second step only 2 bytes were read, and the array still contains the `c` from the first step. The text `dec`
is the typical error of code that ignores the result of `read`. The correct text `de` uses the range from 0 to `n`.

### Methods that read more at once

- `readAllBytes()` (Java 9) reads to the end and returns a `byte[]`. It fits small data only.
- `readNBytes(int)` (Java 11) waits until the requested number of bytes is read or the stream ends. The returned
  array can be shorter if the stream ends early.
- `transferTo(OutputStream)` (Java 9) copies all remaining bytes and returns their number as a `long`. `Reader` has
  a similar method since Java 10.
- `skipNBytes(long)` (Java 12) skips exactly this number of bytes or throws an `EOFException`. The older
  `skip(long)` may skip fewer bytes and returns how many it skipped.

The method `available()` returns an estimate of the bytes that can be read without waiting. It is not the length of
the stream. Code that creates an array of the size `available()` and reads once can lose data.

### Writing single values

`OutputStream.write(int)` writes one byte: the lowest 8 bits of the argument. The call `write(321)` therefore
writes the byte 65, because 321 is 256 + 65. `Writer.write(int)` writes one character, and `Writer.write(String)`
writes a text. A common mistake is `writer.write(65)` to write the number 65. It writes the letter `A`.

### DataInputStream and DataOutputStream

`DataOutputStream` writes primitive values in a fixed binary form: `writeInt` always writes 4 bytes and `writeLong`
8 bytes, with the highest byte first (big-endian). `DataInputStream` reads them back in the same order. If the data
ends in the middle of a value, `readInt()` throws an `EOFException`. It can't return -1 for the end, because -1 is
a valid `int`.

## 2. Decorators and buffering

### Wrapping one stream in another

The `java.io` classes follow the decorator pattern. A stream takes another stream in its constructor and adds one
feature, such as buffering, decoding or decompression. The features can be combined in any useful order.

```java
Files.writeString(Path.of("data.txt"), "first line\nsecond line\n");
try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(new FileInputStream("data.txt"), StandardCharsets.UTF_8))) {
    System.out.println(reader.readLine());
}
```

```output
first line
```

In this chain, `FileInputStream` reads bytes from the file, `InputStreamReader` turns them into characters, and
`BufferedReader` adds a buffer and the method `readLine()`. Closing the outer `BufferedReader` also closes the two
inner streams.

### Why buffering matters

A `FileInputStream` has no buffer of its own. Each call of `read()` asks the operating system for one byte, which
is slow. A `BufferedInputStream` reads a large block at once and serves the next calls from memory. In OpenJDK the
default buffer has 8192 bytes, and a second constructor parameter sets another size.

Buffering helps when the program reads or writes many small pieces. If the program already uses a `byte[]` of
several kilobytes, or calls `transferTo`, an additional `BufferedInputStream` brings little or nothing.

### BufferedReader and readLine

`BufferedReader.readLine()` returns the next line without the line terminator. It accepts `\n`, `\r` and `\r\n`. At
the end it returns `null`, not an empty string. An empty line in the middle of the file is returned as `""`.

```java
BufferedReader reader = new BufferedReader(new StringReader("a\r\n\nb"));
String line;
while ((line = reader.readLine()) != null) {
    System.out.println("[" + line + "]");
}
```

```output
[a]
[]
[b]
```

The loop prints three lines. The last line `b` has no line terminator and is still returned. `readLine()` gives no
information about whether the file ended with a line break.

A `BufferedWriter` has the method `newLine()`. It writes the line separator of the operating system: `\r\n` on
Windows and `\n` on Linux and macOS. For a file format with fixed line ends, the program should write `"\n"`
itself.

### mark and reset

Some streams can go back. `mark(limit)` remembers the current position, and `reset()` returns to it. The parameter
says how many bytes may be read before the mark can become invalid. `markSupported()` tells whether a stream can do
it: it is `true` for `BufferedInputStream` and `ByteArrayInputStream` and `false` for `FileInputStream`.

After `reset()`, the next `read()` returns the same byte as the first `read()` after `mark`. If the stream doesn't
support marks, `reset()` throws an `IOException`.

## 3. Closing and flushing

### Why streams have to be closed

An open file uses a file handle of the operating system. The number of handles is limited, and on Windows an open
file often can't be deleted or renamed. Streams implement `Closeable`, so a `try`-with-resources statement closes
them automatically, also when an exception is thrown.

Memory streams are an exception. Closing a `ByteArrayInputStream`, a `ByteArrayOutputStream` or a `StringWriter`
has no effect, and they can be used after `close()`. A `BufferedReader` or a file stream throws an `IOException` if
it is read after it was closed. Calling `close()` a second time on a stream has no effect and throws nothing.

### Data that never reaches the file

A buffered writer keeps characters in memory until the buffer is full. If the program forgets to close or flush it,
the last part is missing in the file.

```java
Path file = Path.of("log.txt");
BufferedWriter writer = new BufferedWriter(new FileWriter("log.txt"));
writer.write("hello");
System.out.println(Files.size(file));
writer.flush();
System.out.println(Files.size(file));
writer.close();
```

```output
0
5
```

Before `flush()` the file is empty, because the five characters are still in the buffer of the `BufferedWriter`.
The method `flush()` passes them on. `close()` flushes a `BufferedWriter` first and then closes it, so `flush()`
right before `close()` isn't needed.

`flush()` hands the data to the operating system. This doesn't guarantee that the data is on the disk after a power
failure. `FileDescriptor.sync()` and `FileChannel.force(true)` ask the operating system to write it to the device.

### Closing order of wrapped streams

It is enough to close the outermost stream, because each decorator closes the stream inside it. If the inner stream
is closed first, the outer stream can't write its buffer any more, and data is lost or an `IOException` is thrown.
In a `try`-with-resources statement with several resources, the last one is closed first, which is the right order
for wrapped streams.

A method that receives a stream as a parameter normally doesn't close it. The code that opened a stream is
responsible for closing it. This rule matters for `System.in` and `System.out`: closing a `Scanner` or a
`PrintStream` around them closes the standard stream for the whole program.

## 4. Charsets when reading and writing

### The default charset

Since Java 18, the default charset of the Java API is UTF-8 on every operating system. Before that, it depended on
the system, for example windows-1252 on many Windows computers. The classes `FileReader`, `FileWriter`,
`InputStreamReader` and the method `String.getBytes()` use the default charset if no charset is given. `FileReader`
and `FileWriter` have constructors with a `Charset` parameter since Java 11.

The methods of the class `Files`, such as `readString`, `readAllLines` and `newBufferedReader`, have always used
UTF-8 when no charset is given. They never depended on the default charset.

`System.out` is a special case. Its charset is in the system property `stdout.encoding` and can differ from UTF-8,
because it has to fit the terminal.

### Wrong charset: exception or replacement

If bytes don't fit the charset, the classes behave differently. An `InputStreamReader`, a `FileReader` and the
constructor `new String(bytes, charset)` replace invalid bytes with the character U+FFFD, and the program doesn't
notice the damage. The methods of `Files` are strict and throw a `MalformedInputException`, a subclass of
`IOException`.

```java
Path file = Path.of("latin1.txt");
Files.writeString(file, "café", StandardCharsets.ISO_8859_1);
try {
    Files.readString(file);
} catch (MalformedInputException e) {
    System.out.println("Files.readString: not valid UTF-8");
}
try (Reader reader = new FileReader("latin1.txt", StandardCharsets.UTF_8)) {
    StringWriter text = new StringWriter();
    reader.transferTo(text);
    System.out.println(text.toString().equals("caf\uFFFD"));
}
System.out.println(Files.readString(file, StandardCharsets.ISO_8859_1).length());
```

```output
Files.readString: not valid UTF-8
true
4
```

The file was written in ISO-8859-1, where `é` is the single byte `0xE9`. This byte alone is not valid UTF-8.
`Files.readString` reports it, while the `FileReader` returns a replacement character. The correct charset reads
the four characters. ISO-8859-1 itself never reports an error, because every byte value is a character in it.

The same difference exists for writing. An `OutputStreamWriter` writes `?` for a character that the charset doesn't
have. `Files.writeString(path, "€", StandardCharsets.ISO_8859_1)` throws an `UnmappableCharacterException`, because
the euro sign doesn't exist in ISO-8859-1.

### The byte order mark

Some Windows programs start a UTF-8 file with three extra bytes, `EF BB BF`, the byte order mark (BOM). Java
doesn't remove them. After reading, the first character of the text is `\uFEFF`, which is invisible when printed. A
comparison such as `line.equals("name")` fails for the first line of such a file. The program has to check
`text.startsWith("\uFEFF")` and cut off the first character.

### Bytes and characters are not the same number

`Files.size(path)` returns bytes, not characters. In UTF-8 a character needs one to four bytes. The word `café` has
4 characters and 5 bytes in UTF-8. A program that cuts a UTF-8 byte array at a fixed position can cut a character
into two parts. For text, a `Reader` handles this correctly, because it keeps incomplete bytes for the next call.

## 5. Paths

### Path and File

`java.nio.file.Path` was added in Java 7 and replaces `java.io.File` in new code. A `Path` is only a description of
a location. It can be created for a file that doesn't exist, and creating it doesn't touch the disk. The methods
that really access files are in the class `Files`.

| Subject | `File` | `Path` with `Files` |
|---|---|---|
| Delete fails | `delete()` returns `false` | `Files.delete` throws an exception with the reason |
| File is missing | `length()` returns 0 | `Files.size` throws `NoSuchFileException` |
| List a directory | `listFiles()` returns `null` on error | `Files.list` throws an exception |
| Rename | `renameTo` returns `false` on error | `Files.move` throws an exception |
| Symbolic links | Can't be created or detected | `createSymbolicLink`, `isSymbolicLink` |
| Conversion | `file.toPath()` | `path.toFile()` |

The weak point of `File` is error handling. Its methods return `false`, 0 or `null`, and the program doesn't learn
the reason. A forgotten check of `listFiles()` leads to a `NullPointerException`.

### Creating a Path

`Path.of("data", "2024", "report.txt")` joins the parts with the separator of the operating system. `Path.of`
exists since Java 11, and `Paths.get` from Java 7 does the same. Windows also accepts `/` in a path text, so
`Path.of("data/2024/report.txt")` works on all systems. A text with an illegal character, for example the character
with the code 0, throws an `InvalidPathException`, which is unchecked.

A relative path is resolved against the working directory of the process, which is the folder where the program was
started. It is not the folder of the class or of the JAR file. `path.toAbsolutePath()` shows the full location
without checking that the file exists.

### The parts of a Path

```java
Path path = Path.of("data", "2024", "report.txt");
System.out.println(path.getFileName());
System.out.println(path.getNameCount());
System.out.println(path.getName(0));
System.out.println(path.getParent().getFileName());
System.out.println(Path.of("report.txt").getParent());
```

```output
report.txt
3
data
2024
null
```

`getParent()` returns `null` if the path has only one part. A program that creates the parent directory of a file
has to check this case. `getFileName()` returns a `Path`, not a `String`.

> Common mistake: checking the file extension with `path.endsWith(".txt")`. `Path.endsWith` compares whole path
> elements, so the result is `false` for `report.txt`. The correct check uses the text:
> `path.toString().endsWith(".txt")`.

### resolve and relativize

`base.resolve(other)` appends a path to a base. If `other` is absolute, the result is `other` itself, and the base
is ignored. `path.resolveSibling(name)` replaces the last part, which is useful for renaming in the same folder.
`a.relativize(b)` calculates the way from `a` to `b`.

The table shows results on Linux. On Windows the same calls give `\` as the separator.

| Call | Result |
|---|---|
| `Path.of("/app").resolve("logs/a.txt")` | `/app/logs/a.txt` |
| `Path.of("/app").resolve("/etc/hosts")` | `/etc/hosts` |
| `Path.of("/app/a.txt").resolveSibling("b.txt")` | `/app/b.txt` |
| `Path.of("/app/logs").relativize(Path.of("/app/conf/x"))` | `../conf/x` |
| `Path.of("/app/./logs/../conf").normalize()` | `/app/conf` |

`relativize` needs two paths of the same kind. If one is absolute and the other is relative, it throws an
`IllegalArgumentException`.

### normalize and toRealPath

`normalize()` removes each `.` from a path, and each `..` together with the part before it. It doesn't look at the
disk, so the result can be wrong if a part is a symbolic link. `toRealPath()` works on the disk: it follows
symbolic links, returns the absolute path of the existing file and throws a `NoSuchFileException` if the file
doesn't exist.

`Path.equals` compares the paths without normalizing them. `Path.of("a/../b").equals(Path.of("b"))` is `false`. To
check whether two paths lead to the same file on disk, a program calls `Files.isSameFile(p1, p2)`.

```java
Path a = Path.of("logs/../notes.txt");
Path b = Path.of("notes.txt");
Files.createDirectory(Path.of("logs"));
Files.writeString(b, "x");
System.out.println(a.equals(b));
System.out.println(a.normalize().equals(b));
System.out.println(Files.isSameFile(a, b));
```

```output
false
true
true
```

## 6. Reading and writing files with Files

### Small files in one call

| Method | Result or effect |
|---|---|
| `Files.readString(path)` | The whole file as one `String` (Java 11) |
| `Files.readAllLines(path)` | A `List<String>` without line terminators |
| `Files.readAllBytes(path)` | A `byte[]` |
| `Files.writeString(path, text)` | Writes the text as it is (Java 11) |
| `Files.write(path, lines)` | Writes each line followed by a line separator |
| `Files.write(path, bytes)` | Writes the bytes |

The methods in this table open and close the file themselves, so they need no `try`-with-resources. They hold the
whole content in memory and don't fit files of several gigabytes.

`Files.writeString` adds no line break at the end. `Files.write` with a list of lines adds the line separator of
the operating system after every line, also after the last one. Both return the `Path`.

```java
Path file = Path.of("notes.txt");
Files.writeString(file, "one\ntwo");
Files.writeString(file, "three");
System.out.println(Files.readString(file));
Files.writeString(file, "\nfour", StandardOpenOption.APPEND);
System.out.println(Files.readAllLines(file));
```

```output
three
[three, four]
```

The second call of `writeString` replaced the content of the first one. Only the option `APPEND` keeps the old text
and adds the new text at the end.

### StandardOpenOption

Without options, the write methods of `Files` use `CREATE`, `TRUNCATE_EXISTING` and `WRITE`. They create the file
if it is missing and delete the old content if it exists. As soon as a program passes its own options, these
defaults no longer apply.

| Option | Meaning |
|---|---|
| `READ` | Open for reading |
| `WRITE` | Open for writing |
| `APPEND` | Write at the end |
| `TRUNCATE_EXISTING` | Cut an existing file to length 0 |
| `CREATE` | Create the file if it doesn't exist |
| `CREATE_NEW` | Create the file, fail if it exists |
| `DELETE_ON_CLOSE` | Try to delete the file when it is closed |

`APPEND` alone doesn't create a file. If the file is missing, `Files.writeString(path, text, APPEND)` throws a
`NoSuchFileException`. A log file needs both options, `CREATE` and `APPEND`. The combination `APPEND` with
`TRUNCATE_EXISTING` throws an `IllegalArgumentException`.

The option `WRITE` alone overwrites from the start but doesn't cut the file. Old content that is longer stays at
the end:

```java
Path file = Path.of("code.txt");
Files.writeString(file, "abcdef");
Files.writeString(file, "XY", StandardOpenOption.WRITE);
System.out.println(Files.readString(file));
```

```output
XYcdef
```

`CREATE_NEW` throws a `FileAlreadyExistsException` if the file exists. The check and the creation are one atomic
step, so two processes can't both succeed. A check with `Files.exists` before writing doesn't give this guarantee,
because another process can create the file between the two calls.

### Streams, readers and writers from Files

For data that is processed piece by piece, `Files` has factory methods. `Files.newInputStream` and
`Files.newOutputStream` return byte streams without a buffer. `Files.newBufferedReader` and
`Files.newBufferedWriter` return buffered character streams in UTF-8 by default. All of them have to be closed by
the program.

```java
Path file = Path.of("numbers.txt");
try (BufferedWriter writer = Files.newBufferedWriter(file)) {
    for (int i = 1; i <= 3; i++) {
        writer.write("n" + i);
        writer.newLine();
    }
}
System.out.println(Files.readAllLines(file));
```

```output
[n1, n2, n3]
```

The older constructor `new FileWriter(name)` also deletes the old content. The constructor
`new FileWriter(name, true)` appends. A boolean in this place is easy to misread, and `StandardOpenOption.APPEND`
says clearly what happens.

### Exceptions of the two APIs

The old streams throw a `FileNotFoundException` for several problems: the file is missing, it is a directory, or
the access is denied. The class `Files` has a separate exception for most cases, such as `NoSuchFileException`,
`AccessDeniedException`, `FileAlreadyExistsException`, `DirectoryNotEmptyException` and `NotDirectoryException`.
They are subclasses of `FileSystemException`, which is an `IOException`. Its method `getFile()` returns the path
that caused the problem.

`NoSuchFileException` is not a subclass of `FileNotFoundException`. When code moves from `new FileInputStream(...)`
to `Files.newInputStream(...)`, an old `catch (FileNotFoundException e)` no longer catches the missing file.

The next example compiles and throws a `NoSuchFileException`, because the folder `reports` doesn't exist. The write
methods create missing files, but never missing directories.

```java throws
Files.writeString(Path.of("reports", "march.txt"), "content");
```

The fix is a call of `Files.createDirectories(path.getParent())` before writing.

## 7. Copying, moving and deleting

### Files.copy

`Files.copy(source, target)` throws a `FileAlreadyExistsException` if the target exists. The option
`StandardCopyOption.REPLACE_EXISTING` replaces it. The target has to be the full path of the new file. Unlike the
shell command `cp`, `Files.copy` doesn't copy a file into a target that is an existing directory. The program has
to write `directory.resolve(source.getFileName())`.

```java
Path source = Path.of("a.txt");
Path target = Path.of("b.txt");
Files.writeString(source, "new");
Files.writeString(target, "old");
try {
    Files.copy(source, target);
} catch (FileAlreadyExistsException e) {
    System.out.println("exists: " + e.getFile());
}
Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
System.out.println(Files.readString(target));
```

```output
exists: b.txt
new
```

`Files.copy` with a directory creates only an empty directory. The files inside are not copied. A full copy has to
walk the directory tree. The option `COPY_ATTRIBUTES` also copies file attributes such as the last modified time,
as far as the file systems support it.

Two other versions of `Files.copy` connect files with streams. `Files.copy(inputStream, path)` saves a stream to a
file, for example a download, and returns the number of bytes. `Files.copy(path, outputStream)` writes a file into
a stream. Neither version closes the stream that it receives.

### Files.move

`Files.move(source, target)` moves or renames a file. It also needs `REPLACE_EXISTING` if the target exists. A
directory with content can be renamed inside the same file system. Moving it to another disk can fail with an
`IOException`, because then every file would have to be copied.

The option `ATOMIC_MOVE` guarantees that other processes see either the old state or the complete new one. If the
file system can't do this, an `AtomicMoveNotSupportedException` is thrown. A safe way to update an important file
is to write a temporary file in the same directory and then move it over the old file with `ATOMIC_MOVE`. A crash
in the middle of the writing then never leaves half of the file. The specification lets each system decide whether
an atomic move replaces an existing target. OpenJDK does replace it on Linux and Windows.

### Files.delete

`Files.delete(path)` throws a `NoSuchFileException` if the file doesn't exist. `Files.deleteIfExists(path)` returns
`false` in this case. Both throw a `DirectoryNotEmptyException` for a directory that still has content. Java has no
single call that deletes a directory with everything in it.

To delete a tree, the program has to delete the files first and the directories last. `Files.walk` returns a
directory before its content, so the order has to be reversed:

```java
Path root = Files.createDirectories(Path.of("work", "sub")).getParent();
Files.writeString(root.resolve("sub").resolve("a.txt"), "x");
try (Stream<Path> paths = Files.walk(root)) {
    for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(p);
    }
}
System.out.println(Files.exists(root));
```

```output
false
```

The reverse order works because a path sorts after its parent directory. The loop deletes `a.txt` first, then
`sub`, then `work`.

## 8. Directories, attributes and temporary files

### Creating directories

`Files.createDirectory(path)` creates one directory. It throws a `NoSuchFileException` if the parent is missing and
a `FileAlreadyExistsException` if the directory exists. `Files.createDirectories(path)` creates all missing parents
too and doesn't complain if the directory already exists. It throws a `FileAlreadyExistsException` only if a file
with this name is in the way.

### Listing and walking

`Files.list(dir)` returns a `Stream<Path>` with the direct children only. `Files.walk(dir)` goes through the whole
tree and includes the start directory itself. `Files.walk(dir, 1)` limits the depth to the start directory and its
children. `Files.find(dir, depth, condition)` is similar to `walk` with a filter that also receives the attributes
of each file. The order of the entries in one directory is not specified.

```java
Files.createDirectories(Path.of("src/util"));
Files.writeString(Path.of("src/Main.java"), "");
Files.writeString(Path.of("src/util/Text.java"), "");
try (Stream<Path> list = Files.list(Path.of("src"));
     Stream<Path> walk = Files.walk(Path.of("src"))) {
    System.out.println(list.count());
    System.out.println(walk.count());
}
```

```output
2
4
```

`Files.list` finds `Main.java` and `util`. `Files.walk` finds four paths: `src`, `Main.java`, `util` and
`Text.java`. Both streams keep a directory open, so they belong in a `try`-with-resources statement.

`Files.walk` doesn't follow symbolic links unless the option `FileVisitOption.FOLLOW_LINKS` is given. If an error
occurs while the stream is running, for example a directory without read permission, the stream throws an
`UncheckedIOException`, because stream operations can't throw checked exceptions.

### walkFileTree

`Files.walkFileTree(start, visitor)` gives more control. The visitor is usually a subclass of
`SimpleFileVisitor<Path>` and overrides `preVisitDirectory`, `visitFile`, `visitFileFailed` or
`postVisitDirectory`. Each method returns a `FileVisitResult`: `CONTINUE`, `SKIP_SUBTREE`, `SKIP_SIBLINGS` or
`TERMINATE`. Unlike `Files.walk`, a visitor can handle an unreadable file in `visitFileFailed` and continue with
the next one.

### Glob patterns

`Files.newDirectoryStream(dir, "*.txt")` lists the entries of one directory whose names match a glob pattern. A
glob is not a regular expression: `*` stands for any characters inside one name, `**` also crosses directories, and
`{java,xml}` is a choice.

A `PathMatcher` from `FileSystems.getDefault().getPathMatcher("glob:*.java")` matches the whole path. It returns
`false` for `src/Main.java`, because `*` doesn't cross a separator. The program can match `path.getFileName()`
instead.

### Checking and reading attributes

`Files.exists(path)` returns `false` if the file is missing, but also if the program isn't allowed to find out.
`Files.notExists(path)` returns `true` only if the file is known to be missing. In the unclear case both return
`false`, so `!Files.exists(path)` and `Files.notExists(path)` are not always the same.

`Files.size`, `Files.isDirectory`, `Files.isRegularFile` and `Files.getLastModifiedTime` read one attribute each.
`Files.readAttributes` reads several with one access to the file system:

```java
Path file = Files.writeString(Path.of("a.txt"), "hello");
Files.setLastModifiedTime(file, FileTime.from(Instant.parse("2024-03-05T10:00:00Z")));
BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
System.out.println(attributes.size());
System.out.println(attributes.isRegularFile());
System.out.println(attributes.lastModifiedTime());
```

```output
5
true
2024-03-05T10:00:00Z
```

File permissions depend on the system. `Files.getPosixFilePermissions(path)` works on Linux and macOS and returns a
set of constants such as `OWNER_READ`. On Windows it throws an `UnsupportedOperationException`.

### Temporary files

`Files.createTempFile("report", ".csv")` creates an empty file with a unique name in the temporary folder of the
system and returns its path. If the second argument is `null`, the suffix is `.tmp`.
`Files.createTempDirectory("work")` creates a directory. The JVM doesn't delete these files automatically.

A program should delete its temporary files in a `finally` block or open them with the option `DELETE_ON_CLOSE`.
The method `File.deleteOnExit()` deletes the file only when the JVM ends normally. In a server that runs for
months, such files and the list of their names keep growing.

## 9. Large files and lazy streams

### Files.lines

`Files.lines(path)` returns a `Stream<String>` that reads the file line by line. Only a small part of the file is
in memory at a time, so it fits files of any size. `Files.readAllLines(path)` returns a `List<String>` and needs
memory for all lines at once.

```java
Path log = Path.of("app.log");
Files.writeString(log, "INFO start\nERROR disk full\nINFO work\nERROR timeout\n");
try (Stream<String> lines = Files.lines(log)) {
    System.out.println(lines.filter(l -> l.startsWith("ERROR")).count());
}
```

```output
2
```

The stream from `Files.lines` holds an open file. A terminal operation such as `count()` doesn't close it. Without
`try`-with-resources the file stays open for an unknown time, and on Windows it often can't be deleted. Streams
from collections don't have this problem, because they hold no resource.

The methods `Files.lines`, `Files.list`, `Files.walk` and `Files.find` have to be closed. The methods
`readAllLines`, `readString` and `readAllBytes` return finished data, and there is nothing to close.

### Errors while a lazy stream runs

`Files.lines` throws a normal `IOException` if the file can't be opened. An error that happens later, while lines
are read, arrives as an `UncheckedIOException`. Its `getCause()` returns the original `IOException`.

```java
Path file = Path.of("bad.txt");
Files.write(file, new byte[] {'o', 'k', '\n', (byte) 0xE9, 'x'});
try (Stream<String> lines = Files.lines(file)) {
    lines.forEach(line -> { });
} catch (UncheckedIOException e) {
    System.out.println(e.getCause() instanceof MalformedInputException);
}
```

```output
true
```

The file has a byte that is not valid UTF-8. The open succeeds, and the problem appears only when the stream
reaches the byte. A `catch (IOException e)` would not catch this exception, because `UncheckedIOException` is a
`RuntimeException`.

### A stream that outlives its file

A method must not return the stream from inside a `try`-with-resources statement. The file is closed when the
method returns, and the caller gets a closed stream. The next code compiles and throws an `IllegalStateException`:

```java throws
Stream<String> read(Path path) throws IOException {
    try (Stream<String> lines = Files.lines(path)) {
        return lines;
    }
}
Files.writeString(Path.of("a.txt"), "one\ntwo");
System.out.println(read(Path.of("a.txt")).count());
```

Two fixes are possible. The method can return a finished result, such as `lines.toList()`. Or it can return the
open stream without a `try`, and its documentation says that the caller has to close it.

### Reading a part of a file

`RandomAccessFile` reads and writes at any position. `seek(position)` sets the position in bytes, and `length()`
returns the size. The constructor needs a mode: `"r"` for reading, or `"rw"` for reading and writing (`"rws"` and
`"rwd"` also write every change to the device at once). The mode `"w"` doesn't exist and causes an
`IllegalArgumentException`. With `"r"` a missing file causes a `FileNotFoundException`, and with `"rw"` it is
created.

## 10. Console, Scanner and PrintStream

### Standard streams

A Java process starts with three standard streams. `System.in` is an `InputStream`. `System.out` and `System.err`
are `PrintStream` objects. Normal results belong to `System.out` and messages about problems to `System.err`, so a
user can redirect them separately. `System.setOut(printStream)` replaces the standard output, which is useful in
tests.

```java
PrintStream original = System.out;
ByteArrayOutputStream memory = new ByteArrayOutputStream();
System.setOut(new PrintStream(memory, true, StandardCharsets.UTF_8));
System.out.print("captured");
System.setOut(original);
System.out.println(memory.toString(StandardCharsets.UTF_8).length());
```

```output
8
```

The word `captured` was written to memory and not to the screen. After the second call of `setOut`, the normal
output works again and prints the length 8.

### PrintStream hides exceptions

The methods `print`, `println` and `printf` of a `PrintStream` never throw an `IOException`. If writing fails, the
stream only sets an internal error flag, and `checkError()` returns `true`. `PrintWriter` works in the same way. A
program that writes an important file through a `PrintStream` or a `PrintWriter` can lose data without any message.
A `BufferedWriter` throws an `IOException` and is safer for this purpose.

A `PrintWriter` can flush automatically, but only if its constructor gets `true` for `autoFlush`, and then only
after `println`, `printf` and `format`, not after `print`.

### Scanner and BufferedReader

`Scanner` splits text into tokens and converts them, for example with `nextInt()`. The default separator is white
space. `BufferedReader` only reads lines and characters, but it is faster for large input.

| Subject | `Scanner` | `BufferedReader` |
|---|---|---|
| Reads | Tokens, numbers and lines | Characters and lines |
| At the end | `NoSuchElementException` | `readLine()` returns `null` |
| Read errors | Hidden, see `ioException()` | `IOException` |
| Speed | Slower, uses regular expressions | Fast |

`nextInt()` throws an `InputMismatchException` if the next token isn't an `int`. The wrong token stays in the
input. A loop that catches the exception and calls `nextInt()` again therefore runs forever, unless it removes the
token with `next()`. The method `hasNextInt()` checks the token without an exception.

### nextInt followed by nextLine

`nextInt()` reads only the number and leaves the line break in the input. A following `nextLine()` returns the rest
of this line, which is usually an empty string.

```java
Scanner scanner = new Scanner("42\nAnna\n");
int number = scanner.nextInt();
String first = scanner.nextLine();
String second = scanner.nextLine();
System.out.println(number + " [" + first + "] [" + second + "]");
```

```output
42 [] [Anna]
```

The program expects the name after the number, but the first `nextLine()` returns the empty rest of the first line.
One fix is an extra `nextLine()` after `nextInt()`. Another fix is to read whole lines and to convert them with
`Integer.parseInt`.

The constructor `new Scanner("data.txt")` doesn't open a file. It scans the text `data.txt` itself. A file needs
`new Scanner(Path.of("data.txt"))`.

### Console and passwords

`System.console()` returns a `Console` object for interactive programs. In Java 21 it returns `null` by default if
the input or output is redirected, for example in an IDE or a background service. `Console.readPassword()` doesn't
show the typed characters and returns a `char[]`. An array can be overwritten after use, while a `String` can't be
changed and stays in memory until it is collected.

## 11. Channels and ByteBuffer

### FileChannel

The package `java.nio` works with channels and buffers. A `FileChannel` reads from a file into a `ByteBuffer` and
writes from a `ByteBuffer` into a file. One channel can do both if it was opened with `READ` and `WRITE`. A channel
has a position that can be changed with `position(long)`. Writing to a channel that is open only for reading throws
a `NonWritableChannelException`.

### Position, limit and capacity

A `ByteBuffer` has a fixed `capacity`, a `position` for the next read or write, and a `limit` where reading or
writing stops. A new buffer has position 0, and its limit is equal to its capacity. After a program has put data
into a buffer, it calls `flip()` before it reads the data.

```java
import java.nio.ByteBuffer;
ByteBuffer buffer = ByteBuffer.allocate(8);
buffer.put((byte) 10).put((byte) 20);
System.out.println(buffer.position() + " " + buffer.limit());
buffer.flip();
System.out.println(buffer.position() + " " + buffer.limit());
System.out.println(buffer.get() + " " + buffer.get() + " " + buffer.hasRemaining());
```

```output
2 8
0 2
10 20 false
```

After two `put` calls the position is 2. The method `flip()` sets the limit to the old position and the position to
0, so exactly the two written bytes can be read. Without `flip()`, reading would start at position 2 and return
zeros.

| Method | Position | Limit | Used for |
|---|---|---|---|
| `flip()` | 0 | Old position | Reading what was just written |
| `clear()` | 0 | Capacity | Filling the buffer again |
| `rewind()` | 0 | Unchanged | Reading the same data again |
| `compact()` | Number of unread bytes | Capacity | Keeping unread bytes and adding more |

`clear()` doesn't erase the bytes. It only resets the position and the limit, and the next `put` calls overwrite
the old content.

Reading past the limit with `get()` throws a `BufferUnderflowException`. Writing past the limit with `put()` throws
a `BufferOverflowException`. A buffer doesn't grow. Multi-byte values such as `putInt` use big-endian order by
default, and `order(ByteOrder.LITTLE_ENDIAN)` changes it.

### Reading a file with a channel

```java
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
Path file = Files.writeString(Path.of("digits.txt"), "1234567890");
int total = 0;
try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
    ByteBuffer buffer = ByteBuffer.allocate(4);
    while (channel.read(buffer) != -1) {
        buffer.flip();
        while (buffer.hasRemaining()) {
            total += buffer.get() - '0';
        }
        buffer.clear();
    }
}
System.out.println(total);
```

```output
45
```

The example adds the ten digits and prints 45. It reads the file in blocks of at most four bytes, and
`channel.read(buffer)` returns -1 at the end of the file. After the inner loop, the position is equal to the limit.
If the program forgets `clear()`, the buffer has no free space, `read` returns 0 again and again, and the loop
never ends.

`channel.write(buffer)` may write fewer bytes than the buffer has, depending on the channel. Portable code writes
in a loop, `while (buffer.hasRemaining()) channel.write(buffer);`.

### Direct buffers and memory mapping

`ByteBuffer.allocate` creates a buffer on the Java heap. `ByteBuffer.allocateDirect` creates a buffer outside the
heap. The operating system can use a direct buffer without an extra copy, but creating it costs more. It fits large
buffers that live long and are used for input and output.

`channel.map(mode, position, size)` maps a part of a file into memory and returns a `MappedByteBuffer`. The program
then reads the file like an array, and the operating system loads the pages when they are needed. This fits large
files with access at many different positions. One `MappedByteBuffer` can't be larger than `Integer.MAX_VALUE`
bytes. The modes are `READ_ONLY`, `READ_WRITE` and `PRIVATE`. In the mode `PRIVATE`, changes are not written to the
file.

A mapping stays valid after the channel is closed. The `MappedByteBuffer` has no `close` method, and the memory is
released only when the buffer is garbage collected. On Windows this can prevent the file from being deleted for a
while.

## 12. Properties, resources and watching files

### Properties files

`java.util.Properties` reads simple settings of the form `key=value`. Lines that start with `#` or `!` are
comments. The separator can be `=`, `:` or white space. All values are strings. `getProperty(key)` returns `null`
for a missing key, and `getProperty(key, defaultValue)` returns the default.

```java
Properties settings = new Properties();
settings.load(new StringReader("# server\nport = 8080\nfolder=C:\\temp\\new"));
System.out.println(Integer.parseInt(settings.getProperty("port")) + 1);
System.out.println(settings.getProperty("host", "localhost"));
System.out.println(settings.getProperty("folder").contains("\\"));
```

```output
8081
localhost
false
```

The backslash is an escape character in a properties file. The text `C:\temp\new` in the file loses its
backslashes: `\t` becomes a tab and `\n` a line break. A Windows path has to be written as `C:\\temp\\new` or
`C:/temp/new` in the file.

White space around the separator is ignored, but white space at the end of a value belongs to the value. A line
`port = 8080 ` with a space at the end gives `"8080 "`, and `Integer.parseInt` fails with a
`NumberFormatException`.

`Properties.load(InputStream)` always reads ISO-8859-1. For a file in UTF-8, the program has to use `load(Reader)`
with a reader for UTF-8, for example from `Files.newBufferedReader(path)`.

### Resources on the class path

Files that belong to the program, such as templates, are packed into the JAR file. They are not files of the
operating system any more, so `new File(...)` and `Path.of(...)` can't find them. They are read with
`getResourceAsStream`.

`SomeClass.class.getResourceAsStream("texts.txt")` looks in the package of the class. With a slash at the start,
`"/texts.txt"`, it looks in the root of the class path. The method with the same name in `ClassLoader` always
starts at the root and expects a name without a slash at the start.

If the resource doesn't exist, `getResourceAsStream` returns `null` and throws no exception. The error appears
later as a `NullPointerException`. The names are case-sensitive inside a JAR file, even on Windows. A resource can
therefore be found in the IDE and be missing after packaging.

### WatchService

A `WatchService` reports changes in a directory. The program registers a directory for the events `ENTRY_CREATE`,
`ENTRY_MODIFY` and `ENTRY_DELETE` and then waits for keys. The loop below runs until the directory can't be watched
any more:

```java compile
Path dir = Path.of("inbox");
try (WatchService watcher = FileSystems.getDefault().newWatchService()) {
    dir.register(watcher, StandardWatchEventKinds.ENTRY_CREATE);
    while (true) {
        WatchKey key = watcher.take();
        for (WatchEvent<?> event : key.pollEvents()) {
            System.out.println(event.kind() + " " + event.context());
        }
        if (!key.reset()) break;
    }
}
```

`take()` waits for the next key, and `poll()` returns `null` at once if there is none. After the events are
processed, the program has to call `key.reset()`. Without it, the key reports no further events. `reset()` returns
`false` if the directory is no longer accessible.

A registration covers one directory and not its sub-directories. `event.context()` is a path relative to the
watched directory, so `dir.resolve(...)` gives the full path. The event `OVERFLOW` means that events were lost, and
it can arrive without being registered. An `ENTRY_CREATE` event can arrive before the other program has finished
writing the file.

## 13. ZIP, GZIP and safe paths

### GZIP and ZIP

GZIP compresses one stream of data and stores no directory structure. ZIP is an archive with many entries, each
with a name. The classes are in `java.util.zip`: `GZIPOutputStream` and `GZIPInputStream` for GZIP, and
`ZipOutputStream`, `ZipInputStream` and `ZipFile` for ZIP.

```java
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
ByteArrayOutputStream packed = new ByteArrayOutputStream();
try (GZIPOutputStream gzip = new GZIPOutputStream(packed)) {
    gzip.write("a".repeat(10_000).getBytes(StandardCharsets.UTF_8));
}
System.out.println(packed.size() < 100);
InputStream in = new GZIPInputStream(new ByteArrayInputStream(packed.toByteArray()));
System.out.println(in.readAllBytes().length);
```

```output
true
10000
```

The text of 10,000 equal letters needs fewer than 100 bytes after compression. The compressed data is complete only
after `close()` or `finish()`, so the program reads `packed` after the `try` block. A `GZIPInputStream` throws a
`ZipException` in its constructor if the data isn't in GZIP format.

### Writing and reading a ZIP archive

A `ZipOutputStream` needs a call of `putNextEntry(new ZipEntry(name))` before the content of each entry. The same
name twice causes a `ZipException`. `ZipInputStream.getNextEntry()` returns the entries one after another and
`null` at the end. While an entry is read, -1 means the end of this entry and not of the whole archive.

`ZipFile` opens an archive from a file and can go directly to one entry with `getEntry(name)`. A `ZipInputStream`
has to read from the start, but it works with any stream, for example with an upload. The names in an archive use
`/` as the separator, and the name of a directory ends with `/`.

An archive can also be used as a file system. `FileSystems.newFileSystem(Path.of("data.zip"))` returns a
`FileSystem` whose paths work with `Files.copy`, `Files.walk` and the other methods of `Files`. It has to be closed
after use.

### Path traversal

A file name that comes from a user or a web request is dangerous. A name such as `../../etc/passwd` leaves the
intended directory, and an absolute name replaces the base directory completely in `resolve`. This attack is called
path traversal. The program has to normalize the result and check that it is still inside the base directory.

```java
Path safeResolve(Path base, String name) {
    Path root = base.toAbsolutePath().normalize();
    Path target = root.resolve(name).normalize();
    if (!target.startsWith(root)) {
        throw new IllegalArgumentException("Outside of the directory: " + name);
    }
    return target;
}
System.out.println(safeResolve(Path.of("uploads"), "a/../b.txt").getFileName());
try {
    safeResolve(Path.of("uploads"), "../secret.txt");
} catch (IllegalArgumentException e) {
    System.out.println(e.getMessage());
}
```

```output
b.txt
Outside of the directory: ../secret.txt
```

The check has to use `Path.startsWith`, which compares whole path elements. A check with strings accepts
`/data/uploads-old/x` as a path inside `/data/uploads`, because the text starts with the same characters. Without
`normalize()`, the path `/data/uploads/../secret.txt` also seems to start with `/data/uploads`.

The method `normalize()` doesn't know symbolic links. If users can create links inside the directory, the program
should compare the results of `toRealPath()` for existing files.

### Zip slip and zip bombs

The same attack exists in archives and is called *zip slip*. The name of a ZIP entry can contain `../`, and a
simple unpacking loop then writes files outside the target directory. Each entry name needs the same check as a
name from a user before the file is written.

A *zip bomb* is a small archive that becomes huge when it is unpacked. A program that unpacks archives from
strangers should count the bytes it really writes and stop at a limit. `ZipEntry.getSize()` isn't enough for this
check, because the value comes from the archive itself, and it can be -1 for "unknown".

## 14. Object serialization

### Writing and reading objects

Java serialization turns an object into bytes and back. The class has to implement `java.io.Serializable`, an
interface without methods. `ObjectOutputStream.writeObject` writes the object with all objects that it refers to,
and `ObjectInputStream.readObject` creates a copy.

```java
class User implements Serializable {
    private static final long serialVersionUID = 1L;
    String name;
    transient String password;
    User(String name, String password) { this.name = name; this.password = password; }
}
ByteArrayOutputStream bytes = new ByteArrayOutputStream();
try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
    out.writeObject(new User("Anna", "secret"));
}
InputStream source = new ByteArrayInputStream(bytes.toByteArray());
ObjectInputStream in = new ObjectInputStream(source);
User copy = (User) in.readObject();
System.out.println(copy.name + " " + copy.password);
```

```output
Anna null
```

A field with the keyword `transient` is not written. After reading, it has the default value of its type: `null`, 0
or `false`. Static fields are not written either, because they belong to the class and not to the object.

`readObject()` returns `Object`, so the result needs a cast. It declares the checked `ClassNotFoundException`,
which is thrown if the class of the object isn't on the class path of the reading program.

### Fields that are not serializable

If an object in the graph doesn't implement `Serializable`, `writeObject` throws a `NotSerializableException` with
the name of the class. The compiler doesn't check this. The next code compiles and fails at run time, because
`Engine` is not serializable:

```java throws
class Engine { }
class Car implements Serializable {
    Engine engine = new Engine();
}
new ObjectOutputStream(new ByteArrayOutputStream()).writeObject(new Car());
```

There are three usual fixes: `Engine` implements `Serializable`, the field becomes `transient`, or the class `Car`
writes the needed values itself in a private method `writeObject(ObjectOutputStream)`.

### Constructors are not called

When an object is read, the constructor of its serializable class does not run. The field values come directly from
the stream. Checks in the constructor are skipped, and initial values of `transient` fields are not set again. Java
runs only the constructor without parameters of the first superclass that is not serializable. If this superclass
has no such constructor that the subclass can access, reading fails with an `InvalidClassException`.

Records are different. A record is always created through its canonical constructor, so its checks also run when it
is read. An enum constant is written with its name only, and reading returns the existing constant. This is why an
enum singleton stays a singleton. A normal singleton class needs a method `readResolve()` that returns the one
instance.

### serialVersionUID

Each serializable class has a version number, the field `private static final long serialVersionUID`. It is written
into the stream. When the class that reads has a different number, `readObject` throws an `InvalidClassException`.

If a class doesn't declare the field, the number is calculated from its name, its interfaces, its fields, its
methods and other details. Adding a public method changes the number, and old files can't be read any more. The
result can even differ between compilers. For this reason a serializable class should declare the field.

With the same `serialVersionUID`, some changes are compatible. A new field gets its default value when old data is
read. A field that was removed from the class is ignored. A changed type of a field with the same name, for example
from `int` to `String`, is not compatible.

### The same object twice

An `ObjectOutputStream` remembers which objects it has written. If the same object is written again, only a
reference to the first copy is stored. This keeps shared references and cycles intact, but changes between the two
calls are lost.

```java
ByteArrayOutputStream bytes = new ByteArrayOutputStream();
ObjectOutputStream out = new ObjectOutputStream(bytes);
List<String> list = new ArrayList<>(List.of("a"));
out.writeObject(list);
list.add("b");
out.writeObject(list);
out.close();
InputStream source = new ByteArrayInputStream(bytes.toByteArray());
ObjectInputStream in = new ObjectInputStream(source);
System.out.println(in.readObject() + " " + in.readObject());
```

```output
[a] [a]
```

The list already had the element `b` at the second call, but the stream contains only a reference to the first
state. The call `out.reset()` between the two writes clears the memory of the stream, and `out.writeUnshared(list)`
writes a new copy of the list object.

### Security and alternatives

Reading serialized data from an untrusted source is dangerous. The stream decides which classes on the class path
are created, and their `readObject` methods run before the program can check the result. Attackers have used this
to run their own code. The cast after `readObject()` comes too late to help.

The safest rule is not to use Java serialization for data from outside. If it can't be avoided, an
`ObjectInputFilter`, available since Java 9, limits the allowed classes, the depth and the size. The filter
`ObjectInputFilter.Config.createFilter("com.shop.Order;java.base/*;!*")` allows one class and the classes of the
module `java.base` and rejects everything else. It is set with `in.setObjectInputFilter(filter)` before the first
read.

For files and network messages, formats such as JSON, XML or Protocol Buffers are usually better. They don't depend
on Java classes, other languages can read them, and the format can change without `serialVersionUID`. The classes
for JSON are not part of the JDK, so a library is needed.
