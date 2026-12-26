---
title: Date and Time
pdf: Java Guide - 11 Date and Time.pdf
brand: Complete Java Guide
disclaimer: Written for the KnowGauge sample library. The examples were checked with Java 21.
---

# Date and Time

This chapter explains how Java programs work with dates, times, time zones and amounts of time. It covers the
`java.time` package, the old classes it replaced, and the mistakes that dates cause in real programs.

**In this chapter:**

- Why `java.time` exists
- The main types and how to choose one
- Creating dates and times
- Changing dates and times
- `Period` and `Duration`
- Differences and comparisons
- Months, weekdays and adjusters
- Week numbers
- Formatting
- Parsing
- Time zones and offsets
- Daylight saving time
- Instants, epoch values and clocks
- Old types, databases and JSON

## 1. Why java.time exists

### The java.time package

The package `java.time` was added in Java 8. Before that, programs used `java.util.Date`, `java.util.Calendar` and
`java.text.SimpleDateFormat`. The old classes are still in the JDK and are not deprecated as a whole, because a lot
of code and many libraries use them. New code should use `java.time` and convert only at the border to old APIs.

The classes of `java.time` follow three ideas. Every value is immutable, so it can be shared between threads. Every
type says exactly what it contains: a `LocalDate` has no time, and a `LocalTime` has no date. And the default
calendar is the ISO-8601 calendar, which is the calendar used in business almost everywhere today.

### Problems of java.util.Date

A `java.util.Date` is not a date. It holds one number: the milliseconds since 1 January 1970, 00:00 UTC. It has no
time zone and no separate day, month or year. Its `toString` method converts the number with the default time zone
of the JVM, so the same `Date` object prints different text on two servers with different zone settings.

A `Date` is mutable. If a class returns its internal `Date` field from a getter, the caller can change the object
with `setTime`. Classes that use `Date` therefore have to make defensive copies.

```java
class Contract {
    private final Date signed = new Date(0);
    Date getSigned() { return signed; }
}
Contract contract = new Contract();
contract.getSigned().setTime(1000);
System.out.println(contract.getSigned().getTime());
```

```output
1000
```

The field `signed` is `final`, but `final` protects only the reference. The caller changed the date inside the
contract from 0 to 1000 milliseconds. With a `LocalDate` or an `Instant` field this is impossible, because these
classes have no method that changes an existing object.

The deprecated constructor `new Date(year, month, day)` counts years from 1900 and months from 0. The call
`new Date(2024, 3, 5)` does not create a date in March 2024. It creates 5 April of the year 3924.

### Problems of Calendar

`java.util.Calendar` also numbers its months from 0: `Calendar.JANUARY` is 0 and `Calendar.DECEMBER` is 11. Its
days of the week start with `Calendar.SUNDAY` = 1. In `java.time`, months are 1 to 12, and the days of the week are
1 (Monday) to 7 (Sunday).

A `Calendar` is lenient by default. It accepts values that are out of range and rolls them over instead of
reporting an error.

```java
Calendar calendar = new GregorianCalendar(2024, Calendar.FEBRUARY, 30);
System.out.println(calendar.get(Calendar.MONTH) == Calendar.MARCH);
System.out.println(calendar.get(Calendar.DAY_OF_MONTH));
```

```output
true
1
```

The `Calendar` example asks for 30 February 2024 and silently gets 1 March 2024. The same input in `java.time`,
`LocalDate.of(2024, 2, 30)`, throws a `DateTimeException`.

### Problems of SimpleDateFormat

A `SimpleDateFormat` is not thread-safe. It keeps the date it is working on in a field. If two threads use the same
instance at the same time, the results can be wrong dates or strange exceptions such as `NumberFormatException`. A
`static final SimpleDateFormat` constant is therefore a well-known bug. A `DateTimeFormatter` is immutable, and a
`static final DateTimeFormatter` constant is the recommended way to use it.

`SimpleDateFormat` is also lenient, and its `parse(String)` method doesn't need to use the whole text. With the
pattern `yyyy-MM-dd` it accepts `2024-13-01` (it becomes January 2025) and `2024-01-15xyz` (the end is ignored).
Its `parse` method throws the checked `ParseException`, while the parse methods of `java.time` throw the unchecked
`DateTimeParseException`.

## 2. The main types and how to choose one

### What each type contains

| Type | Contains | Example of `toString` |
|---|---|---|
| `LocalDate` | Date | `2024-03-05` |
| `LocalTime` | Time of day | `14:30` |
| `LocalDateTime` | Date and time | `2024-03-05T14:30` |
| `OffsetDateTime` | Date, time and offset from UTC | `2024-03-05T14:30+01:00` |
| `ZonedDateTime` | Date, time, offset and time zone | `2024-03-05T14:30+01:00[Europe/Berlin]` |
| `Instant` | Point on the time line, in UTC | `2024-03-05T13:30:00Z` |

The word *local* in `LocalDate`, `LocalTime` and `LocalDateTime` means "without a time zone". It doesn't mean "in
the time zone of this computer". A `LocalDateTime` of 14:30 can happen at different moments in Tokyo and in Paris,
so it does not describe a point on the time line. `Instant`, `OffsetDateTime` and `ZonedDateTime` do describe one.

### Choosing a type

- `LocalDate` fits a birthday, a public holiday, an invoice date or a due date.
- `LocalTime` fits opening hours or the time of a daily alarm.
- `LocalDateTime` fits a date and time whose zone is known from somewhere else, for example the time on a ticket of
  a local cinema.
- `Instant` fits technical timestamps: when a row was created, when a request arrived, when a token expires.
- `ZonedDateTime` fits an appointment that people attend at a local time in a region, such as a meeting at 09:00 in
  New York.
- `OffsetDateTime` fits the exchange of timestamps with databases, XML and web services, where an offset such as
  `+02:00` is sent but no region.

> Common mistake: storing the creation time of a record as `LocalDateTime.now()`. If servers run in different time
> zones, or the zone setting changes, the stored values can't be ordered or compared correctly. An `Instant` has no
> such problem.

### An offset is not a time zone

An offset is a fixed difference from UTC, for example `+01:00`. A time zone is a region with rules, for example
`Europe/Berlin`, where the offset is `+01:00` in winter and `+02:00` in summer. An `OffsetDateTime` knows only the
offset. It can't tell what the local time in Berlin will be six months later, but a `ZonedDateTime` can.

### Conversions between the types

A conversion that adds missing information usually needs an argument. The exception is `atStartOfDay()`, which adds
the time 00:00. A conversion that drops information needs no argument. A `LocalDate` becomes a `LocalDateTime` with
`atTime(...)` or `atStartOfDay()`. A `LocalDateTime` becomes a `ZonedDateTime` with `atZone(zone)`. An `Instant`
also becomes a `ZonedDateTime` with `atZone(zone)`.

```java
LocalDate date = LocalDate.of(2024, 3, 5);
LocalDateTime dateTime = date.atTime(14, 30);
ZonedDateTime zoned = dateTime.atZone(ZoneId.of("Europe/Berlin"));
Instant instant = zoned.toInstant();
System.out.println(zoned);
System.out.println(instant);
System.out.println(zoned.toLocalTime());
```

```output
2024-03-05T14:30+01:00[Europe/Berlin]
2024-03-05T13:30:00Z
14:30
```

In the conversion example, 14:30 in Berlin is 13:30 in UTC, because Berlin is one hour ahead of UTC in March before
the clocks change. The method `toLocalTime` only cuts off the date and the zone. It does not convert anything.

A `LocalDateTime` has no method `toInstant()` without a parameter. It has `toInstant(ZoneOffset)`, because without
an offset the point on the time line is unknown. The next code does not compile:

```java error
LocalDateTime dateTime = LocalDateTime.of(2024, 3, 5, 14, 30);
Instant instant = dateTime.toInstant();
```

The static `from` methods, for example `LocalDate.from(temporal)`, extract one type from a richer one.
`LocalDate.from(zonedDateTime)` works. `LocalDateTime.from(LocalDate.of(2024, 3, 5))` throws a `DateTimeException`,
because a `LocalDate` has no time to extract.

## 3. Creating dates and times

### of, now and parse

The classes of `java.time` have no public constructors. Objects are created with static factory methods: `of(...)`
from single values, `now()` from the clock, and `parse(...)` from text. A call such as `new LocalDate(2024, 3, 5)`
doesn't compile.

```java
System.out.println(LocalDate.of(2024, 3, 5));
System.out.println(LocalDate.of(2024, Month.MARCH, 5));
System.out.println(LocalDate.ofYearDay(2024, 60));
System.out.println(LocalTime.of(9, 5));
System.out.println(LocalTime.of(9, 5, 30, 250_000_000));
System.out.println(LocalDateTime.of(2024, 3, 5, 9, 0));
```

```output
2024-03-05
2024-03-05
2024-02-29
09:05
09:05:30.250
2024-03-05T09:00
```

`LocalDate.ofYearDay(2024, 60)` returns the 60th day of 2024. January has 31 days, so day 60 is 29 February in the
leap year 2024. In 2023 the same call returns 1 March.

The `toString` method of `LocalTime` leaves out the seconds and the fraction if they are zero, so 9:05 prints as
`09:05`. The fraction is printed with 3, 6 or 9 digits, whichever is the shortest that shows the full value. The
last argument of `LocalTime.of(9, 5, 30, 250_000_000)` is nanoseconds, not milliseconds.

### Validation

The `of` methods check every value. A value that is out of range, or a day that the month doesn't have, causes a
`DateTimeException`. It is a subclass of `RuntimeException`, so it doesn't have to be caught or declared.

```java
int[][] inputs = { {2023, 2, 29}, {2024, 4, 31}, {2024, 13, 1} };
for (int[] in : inputs) {
    try {
        LocalDate.of(in[0], in[1], in[2]);
    } catch (DateTimeException e) {
        System.out.println(e.getMessage());
    }
}
```

```output
Invalid date 'February 29' as '2023' is not a leap year
Invalid date 'APRIL 31'
Invalid value for MonthOfYear (valid values 1 - 12): 13
```

The hour of a `LocalTime` goes from 0 to 23. `LocalTime.of(24, 0)` throws a `DateTimeException`. Midnight is
`LocalTime.of(0, 0)` or the constant `LocalTime.MIDNIGHT`, and it belongs to the start of the day. The constant
`LocalTime.MAX` is `23:59:59.999999999`.

### Parsing ISO text without a formatter

The method `parse(CharSequence)` with one parameter expects the ISO format. `LocalDate.parse("2024-03-05")` works.
`LocalDate.parse("2024-3-5")` throws a `DateTimeParseException`, because ISO dates need two digits for month and
day. `LocalDate.parse("2024-02-30")` throws too, because the ISO formatters of `java.time` are strict about real
dates.

```java
System.out.println(LocalTime.parse("14:30"));
System.out.println(LocalDateTime.parse("2024-03-05T14:30:15"));
System.out.println(Instant.parse("2024-03-05T13:30:00Z"));
System.out.println(OffsetDateTime.parse("2024-03-05T14:30+01:00").getOffset());
```

```output
14:30
2024-03-05T14:30:15
2024-03-05T13:30:00Z
+01:00
```

The letter `T` between date and time is required in ISO text. `LocalDateTime.parse("2024-03-05 14:30")`, with a
space, throws a `DateTimeParseException` at index 10. A trailing `Z` means UTC, and `LocalDateTime.parse` doesn't
accept it, because a `LocalDateTime` has no zone.

### Reading single fields

Getter methods return the parts of a value: `getYear()`, `getDayOfMonth()`, `getDayOfYear()`, `getHour()`,
`getNano()`. The method `getMonth()` returns the enum constant, for example `MARCH`, and `getMonthValue()` returns
the number 3. The method `getDayOfWeek()` returns a `DayOfWeek` constant.

The general method `get(TemporalField)` reads any supported field, for example
`time.get(ChronoField.MINUTE_OF_DAY)`, which is 870 for 14:30. A field that the type doesn't have leads to an
`UnsupportedTemporalTypeException`, a subclass of `DateTimeException`. The method `isSupported(field)` checks this
without an exception: `LocalDate.of(2024, 3, 5).isSupported(ChronoField.HOUR_OF_DAY)` is `false`.

## 4. Changing dates and times

### Every change returns a new object

The methods `plusDays`, `minusMonths`, `withYear` and all similar methods return a new object. The original value
never changes. A typical mistake is to call such a method and ignore its result.

```java
LocalDate due = LocalDate.of(2024, 3, 5);
due.plusDays(30);
System.out.println(due);
due = due.plusDays(30);
System.out.println(due);
```

```output
2024-03-05
2024-04-04
```

The first call of `plusDays(30)` compiles but has no effect, because its result is thrown away. Only the assignment
`due = due.plusDays(30)` makes the variable refer to the new date.

### plus, minus and with

The methods `plusX` and `minusX` move a value by an amount. A negative argument is allowed: `plusDays(-1)` is the
same as `minusDays(1)`. The methods `withX` replace one part and keep the others: `date.withDayOfMonth(1)` is the
first day of the same month.

A `LocalTime` has no date, so it wraps around at midnight. `LocalTime.of(23, 0).plusHours(3)` is `02:00`, and
nothing tells the program that a day has passed. A `LocalDateTime` carries the change into the date: 23:00 on 5
March plus three hours is 02:00 on 6 March.

### The end of the month

Adding months or years to a date can lead to a day that doesn't exist. In this case `java.time` uses the last valid
day of the target month. It never rolls into the following month.

```java
LocalDate jan31 = LocalDate.of(2024, 1, 31);
System.out.println(jan31.plusMonths(1));
System.out.println(jan31.plusMonths(1).plusMonths(1));
System.out.println(jan31.plusMonths(2));
System.out.println(LocalDate.of(2024, 2, 29).plusYears(1));
```

```output
2024-02-29
2024-03-29
2024-03-31
2025-02-28
```

The end-of-month example shows that two steps of one month are not the same as one step of two months. After the
first step the day is 29, and the information that it was 31 is lost. A program that creates monthly due dates
should therefore compute each date from the start date, `start.plusMonths(i)`, and not from the previous due date.

For the same reason, going forward and back again doesn't always return the first date.
`LocalDate.of(2024, 3, 31).minusMonths(1).plusMonths(1)` is 29 March 2024.

The methods `withMonth` and `withYear` also adjust the day to the last valid one. The method `withDayOfMonth`
doesn't adjust: `LocalDate.of(2024, 4, 10).withDayOfMonth(31)` throws a `DateTimeException`, because April has 30
days and the day was requested explicitly.

### Leap years

A year is a leap year if it can be divided by 4, except years that can be divided by 100 but not by 400. So 2024
and 2000 are leap years, and 1900 and 2100 are not. `LocalDate` has the methods `isLeapYear()`, `lengthOfMonth()`
and `lengthOfYear()`. The static method `Year.isLeap(long)` checks a year number without a date.

### The order of the steps matters

When a calculation adds both months and days, the order can change the result. For 30 January 2023, adding one
month and then one day gives 28 February plus one day, which is 1 March. Adding one day first gives 31 January, and
then one month gives 28 February.

The method `plus(Period)` adds the years and months first and the days last.
`LocalDate.of(2023, 1, 30).plus(Period.of(0, 1, 1))` is therefore 1 March 2023.

### Cutting off small units

The method `truncatedTo(unit)` sets all fields smaller than the unit to zero. It exists in `LocalTime`,
`LocalDateTime`, `OffsetDateTime`, `ZonedDateTime` and `Instant`, but not in `LocalDate`. The largest allowed unit
is `ChronoUnit.DAYS`. With `ChronoUnit.MONTHS` the method throws an `UnsupportedTemporalTypeException`.

`truncatedTo` always cuts and never rounds up: 14:47:59 becomes 14:47 with the unit `MINUTES`.

### A range of dates

The method `datesUntil(end)` of `LocalDate`, added in Java 9, returns a `Stream<LocalDate>`. The start date is
included and the end date is excluded. A second parameter sets the step as a `Period`. If the end is before the
start, `datesUntil(end)` throws an `IllegalArgumentException`.

```java
LocalDate first = LocalDate.of(2024, 2, 27);
System.out.println(first.datesUntil(LocalDate.of(2024, 3, 2)).toList());
LocalDate end = LocalDate.of(2024, 3, 13);
System.out.println(first.datesUntil(end, Period.ofWeeks(1)).toList());
```

```output
[2024-02-27, 2024-02-28, 2024-02-29, 2024-03-01]
[2024-02-27, 2024-03-05, 2024-03-12]
```

## 5. Period and Duration

### Two kinds of amounts

A `Period` is an amount in calendar units: years, months and days. A `Duration` is an exact amount in seconds and
nanoseconds. "One month" is a `Period`, because its length depends on the month. "90 minutes" is a `Duration`,
because it is always 5400 seconds.

| Subject | `Period` | `Duration` |
|---|---|---|
| Stores | Years, months, days | Seconds and nanoseconds |
| Text form | `P1Y2M10D` | `PT1H30M` |
| Works with `LocalDate` | Yes | No |
| Works with `LocalTime` and `Instant` | No (`Instant` only with days) | Yes |
| `ofDays(1)` means | One calendar day | Exactly 24 hours |
| `Comparable` | No | Yes |

### Creating a Period

`Period.of(1, 2, 10)` means 1 year, 2 months and 10 days. `Period.ofWeeks(2)` is stored as 14 days, so its text is
`P14D`. A common mistake is a chain of the static methods: `Period.ofYears(1).ofMonths(2)` compiles, but `ofMonths`
is static and ignores the period before the dot. The result is only two months. The correct form is
`Period.ofYears(1).plusMonths(2)`.

A `Period` keeps its three numbers as they are. It doesn't turn 14 months into 1 year and 2 months until
`normalized()` is called. The method `normalized()` never touches the days, because a month has no fixed number of
days.

```java
Period fourteen = Period.ofMonths(14);
System.out.println(fourteen);
System.out.println(fourteen.normalized());
System.out.println(Period.of(0, 0, 45).normalized());
System.out.println(Period.ofMonths(12).equals(Period.ofYears(1)));
```

```output
P14M
P1Y2M
P45D
false
```

`Period.equals` compares the three numbers. So 12 months and 1 year are not equal as periods, although adding them
to a date gives the same result.

### Creating a Duration

A `Duration` is created with `ofSeconds`, `ofMillis`, `ofMinutes`, `ofHours`, `ofDays` or `between`. It has no
`ofMonths` and no `ofYears`. `Duration.ofDays(1)` is exactly 24 hours and prints as `PT24H`, not as `P1D`.

The methods `toHours()`, `toMinutes()` and `toSeconds()` return the whole duration in one unit. The methods
`toHoursPart()`, `toMinutesPart()` and `toSecondsPart()`, added in Java 9, return one part for a display such as
`1:35:20`.

```java
Duration d = Duration.ofSeconds(5720);
System.out.println(d);
System.out.println(d.toMinutes() + " and " + d.toMinutesPart());
System.out.printf("%d:%02d:%02d%n", d.toHours(), d.toMinutesPart(), d.toSecondsPart());
```

```output
PT1H35M20S
95 and 35
1:35:20
```

The duration of 5720 seconds has 95 complete minutes in total. Its minutes part is 35, because the other 60 minutes
are the one hour.

### Text form and parsing

In the ISO text of an amount, the letter `P` starts the text and the letter `T` separates date units from time
units. This is why `P1M` means one month and `PT1M` means one minute. `Period.parse("P1M")` works, and
`Duration.parse("P1M")` throws a `DateTimeParseException`. `Duration.parse("P2DT3H")` works, because days are
allowed in a `Duration` and count as 24 hours each. It prints as `PT51H`.

### Combining amounts with the wrong type

A `LocalDate` supports no units smaller than a day. If a `Duration` is added to it, the code compiles, because
`plus` takes the interface `TemporalAmount`, but it throws an `UnsupportedTemporalTypeException` at run time.

```java throws
LocalDate date = LocalDate.of(2024, 3, 5);
System.out.println(date.plus(Duration.ofDays(1)));
```

The example throws `Unsupported unit: Seconds`, even though the duration is exactly one day, because a `Duration`
gives its amount in seconds. The correct call is `date.plus(Period.ofDays(1))` or simply `date.plusDays(1)`. In the
same way, `LocalTime.of(10, 0).plus(Period.ofDays(1))` throws `Unsupported unit: Days`.

### Calculating with durations

A `Duration` has methods such as `plus`, `minus`, `multipliedBy`, `dividedBy`, `negated` and `abs`. A `Duration`
can be negative: `Duration.between(later, earlier)` has a negative result, and `isNegative()` returns `true`.
`Duration` is `Comparable`, so two durations can be compared with `compareTo`, sorted, or used with
`Collections.max`.

`Duration.dividedBy(long)` returns a `Duration`, and `Duration.dividedBy(Duration)`, added in Java 9, returns a
`long` that says how many times the other duration fits. The result of
`Duration.ofHours(2).dividedBy(Duration.ofMinutes(50))` is 2, because the remainder is cut off.

## 6. Differences and comparisons

### Period.between

`Period.between(start, end)` takes two `LocalDate` values and returns years, months and days together. The end date
is not included. The method `getDays()` of the result is only the days part, not the total number of days. This is
one of the most frequent mistakes with `Period`.

```java
LocalDate start = LocalDate.of(2024, 1, 15);
LocalDate end = LocalDate.of(2024, 3, 20);
Period period = Period.between(start, end);
System.out.println(period + ", days: " + period.getDays());
System.out.println(ChronoUnit.DAYS.between(start, end));
```

```output
P2M5D, days: 5
65
```

Between 15 January and 20 March 2024 there are 65 days. The `Period` describes the same distance as 2 months and 5
days, so `getDays()` is 5. The total number of days comes from `ChronoUnit.DAYS.between(start, end)`.

### ChronoUnit.between

The enum `ChronoUnit` has the method `between(start, end)`, which returns a `long` with the number of complete
units. Incomplete units are cut off. If the end is before the start, the result is negative. The call
`start.until(end, ChronoUnit.DAYS)` does the same.

```java
LocalDate jan31 = LocalDate.of(2024, 1, 31);
System.out.println(ChronoUnit.MONTHS.between(jan31, LocalDate.of(2024, 2, 29)));
System.out.println(ChronoUnit.MONTHS.between(jan31, LocalDate.of(2024, 3, 31)));
LocalDateTime evening = LocalDateTime.of(2024, 3, 5, 20, 0);
LocalDateTime morning = LocalDateTime.of(2024, 3, 6, 8, 0);
System.out.println(ChronoUnit.DAYS.between(evening, morning));
System.out.println(ChronoUnit.DAYS.between(evening.toLocalDate(), morning.toLocalDate()));
```

```output
0
2
0
1
```

Between 31 January and 29 February there are 0 complete months, because day 29 is before day 31. Between 20:00 and
08:00 the next morning there are 0 complete days, because only 12 hours passed. If the question is "how many
calendar days later", both values have to be converted to `LocalDate` first.

`ChronoUnit.HOURS.between` with two `LocalDate` values throws an `UnsupportedTemporalTypeException`, because a
`LocalDate` has no hours. `Duration.between` with two `LocalDate` values throws it as well. One fix is to convert
the dates with `atStartOfDay()`.

### Calculating an age

The age of a person is the number of complete years: `ChronoUnit.YEARS.between(birthday, today)`. Dividing the
number of days by 365 is wrong because of leap years. A person born on 29 February 2004 is 20 years old on 28
February 2025 and becomes 21 on 1 March 2025 according to this method.

### isBefore, isAfter and equals

The date and time classes have the methods `isBefore` and `isAfter`. Both return `false` if the two values are the
same. "Not later than" is therefore written as `!date.isAfter(limit)`. The operators `<` and `>` don't work with
objects and don't compile. The operator `==` compares references, so two equal dates usually give `false`.

A date is in a range with both ends included if `!date.isBefore(from) && !date.isAfter(to)` is `true`.

`LocalDate`, `LocalTime`, `LocalDateTime`, `Instant`, `ZonedDateTime` and `OffsetDateTime` implement `Comparable`,
so lists of them can be sorted without a comparator. The result of `compareTo` is negative, zero or positive. It is
not always -1, 0 or 1, so code should test `< 0` and not `== -1`.

### equals and isEqual with zones

For `ZonedDateTime` and `OffsetDateTime`, `equals` and `isEqual` are different. The method `equals` needs the same
local date-time, the same offset and, for a `ZonedDateTime`, the same zone. The method `isEqual` compares only the
point on the time line.

```java
LocalDateTime twoPm = LocalDateTime.of(2024, 3, 5, 14, 0);
ZonedDateTime paris = twoPm.atZone(ZoneId.of("Europe/Paris"));
ZonedDateTime london = paris.withZoneSameInstant(ZoneId.of("Europe/London"));
System.out.println(london.toLocalTime());
System.out.println(paris.equals(london));
System.out.println(paris.isEqual(london));
System.out.println(paris.compareTo(london) == 0);
```

```output
13:00
false
true
false
```

The two values are the same moment, 14:00 in Paris and 13:00 in London. `isEqual` returns `true`, and `equals`
returns `false`. `compareTo` of `ZonedDateTime` is consistent with `equals`: if the instants are the same, it goes
on to compare the local date-time and the zone, so it isn't 0 here.

## 7. Months, weekdays and adjusters

### DayOfWeek and Month

`DayOfWeek` and `Month` are enums. `DayOfWeek.MONDAY.getValue()` is 1 and `DayOfWeek.SUNDAY.getValue()` is 7.
`Month.JANUARY.getValue()` is 1. The enum method `ordinal()` starts at 0, so `getValue()` is the right method for
the usual numbers. Both enums have `plus` and `minus`, which wrap around: `DayOfWeek.SUNDAY.plus(1)` is `MONDAY`,
and `Month.JANUARY.minus(1)` is `DECEMBER`.

`Month.length(boolean leapYear)` returns the number of days of the month. `Month.FEBRUARY.length(true)` is 29. The
name in a language comes from `getDisplayName`: `Month.MARCH.getDisplayName(TextStyle.FULL, Locale.GERMAN)` returns
`März`, and `TextStyle.SHORT` with `Locale.ENGLISH` returns `Mar`.

### Year, YearMonth and MonthDay

Some values are less than a full date. `YearMonth` fits the expiry date of a credit card, `Year` fits a tax year,
and `MonthDay` fits a birthday without a year. `YearMonth.atDay(int)` and `YearMonth.atEndOfMonth()` return a
`LocalDate`.

```java
YearMonth february = YearMonth.of(2024, 2);
System.out.println(february);
System.out.println(february.atEndOfMonth());
MonthDay leapDay = MonthDay.of(2, 29);
System.out.println(leapDay.isValidYear(2023));
System.out.println(leapDay.atYear(2023));
```

```output
2024-02
2024-02-29
false
2023-02-28
```

The methods `YearMonth.atDay` and `MonthDay.atYear` treat a missing day differently.
`YearMonth.of(2023, 2).atDay(29)` throws a `DateTimeException`. `MonthDay.of(2, 29).atYear(2023)` returns 28
February without an exception.

### TemporalAdjusters

The class `TemporalAdjusters` has ready-made adjusters for rules such as "last day of the month" or "next Friday".
An adjuster is passed to the method `with`, and `with` returns a new object.

```java
LocalDate date = LocalDate.of(2024, 3, 6); // a Wednesday
System.out.println(date.with(TemporalAdjusters.firstDayOfMonth()));
System.out.println(date.with(TemporalAdjusters.lastDayOfMonth()));
System.out.println(date.with(TemporalAdjusters.next(DayOfWeek.FRIDAY)));
System.out.println(date.with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY)));
System.out.println(date.with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.TUESDAY)));
```

```output
2024-03-01
2024-03-31
2024-03-08
2024-03-04
2024-03-19
```

`firstInMonth(MONDAY)` returns the first Monday of the month, 4 March 2024. It can be before the date itself.
`dayOfWeekInMonth(3, TUESDAY)` returns the third Tuesday of the month, 19 March 2024.

### next and nextOrSame

The adjusters `next(day)` and `nextOrSame(day)` differ only if the date already falls on the requested weekday. For
a Friday, `next(FRIDAY)` returns the Friday one week later, and `nextOrSame(FRIDAY)` returns the same date. The
adjusters `previous` and `previousOrSame` work in the same way in the other direction.

The first day of the current week, with Monday as the first day, is
`date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))`. With `previous(MONDAY)` instead, the result would
be wrong on every Monday, because it would be the Monday of the week before.

### Writing an adjuster

`TemporalAdjuster` is a functional interface with the method `adjustInto(Temporal)`. A custom rule can be a lambda.
The helper `TemporalAdjusters.ofDateAdjuster` lets the lambda work directly with `LocalDate`:

```java
TemporalAdjuster nextWorkingDay = TemporalAdjusters.ofDateAdjuster(d ->
        switch (d.getDayOfWeek()) {
            case FRIDAY -> d.plusDays(3);
            case SATURDAY -> d.plusDays(2);
            default -> d.plusDays(1);
        });
System.out.println(LocalDate.of(2024, 3, 8).with(nextWorkingDay));
```

```output
2024-03-11
```

8 March 2024 is a Friday, so the adjuster adds three days and returns Monday, 11 March. Public holidays aren't part
of the JDK. An application has to get them from its own data.

Some value classes are adjusters themselves. `dateTime.with(LocalTime.NOON)` replaces the time of a
`LocalDateTime`, and `date.with(Month.FEBRUARY)` replaces the month of a `LocalDate`.

### Quarters

`ChronoUnit` has no unit for quarters. The class `IsoFields` has the field `QUARTER_OF_YEAR` and the unit
`QUARTER_YEARS`. For 1 May 2024, `date.get(IsoFields.QUARTER_OF_YEAR)` returns 2. The first day of the quarter
comes from `date.with(IsoFields.DAY_OF_QUARTER, 1)`.

## 8. Week numbers

### The ISO week

In the ISO-8601 calendar a week starts on Monday. Week 1 of a year is the week that contains the first Thursday of
the year, which is the same as the first week with at least four days in the new year. The first days of January
can therefore belong to the last week of the old year, and the last days of December to week 1 of the new year.

An ISO year has 52 or 53 weeks. For example, 2020 and 2026 have 53 weeks. So the week number alone is not enough.
It needs the *week-based year*, which can differ from the calendar year for a few days around 1 January.

```java
LocalDate monday = LocalDate.of(2024, 12, 30);
System.out.println(monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
System.out.println(monday.get(IsoFields.WEEK_BASED_YEAR));
System.out.println(monday.format(DateTimeFormatter.ISO_WEEK_DATE));
System.out.println(LocalDate.of(2021, 1, 3).format(DateTimeFormatter.ISO_WEEK_DATE));
```

```output
1
2025
2025-W01-1
2020-W53-7
```

Monday, 30 December 2024, belongs to week 1 of 2025. Sunday, 3 January 2021, belongs to week 53 of 2020. In the ISO
week text, the last digit is the day of the week, from 1 for Monday to 7 for Sunday.

### Weeks of other regions

The rules for weeks depend on the region. `WeekFields.ISO` uses Monday and at least four days in the first week.
`WeekFields.of(Locale.US)` uses Sunday as the first day, and week 1 is the week that contains 1 January, so one day
is enough. An application that shows week numbers should choose the rule on purpose and not take the default locale
of the server.

```java
LocalDate sunday = LocalDate.of(2024, 3, 3);
System.out.println(sunday.get(WeekFields.ISO.weekOfWeekBasedYear()));
System.out.println(sunday.get(WeekFields.of(Locale.US).weekOfWeekBasedYear()));
```

```output
9
10
```

Sunday, 3 March 2024, is the last day of ISO week 9, but in the United States it is the first day of week 10.

### YYYY and yyyy

In a pattern, the capital letter `Y` means the week-based year, and the small letter `y` means the year of the
calendar. A formatter with `YYYY-MM-dd` gives correct text on most days, but wrong text on some days around New
Year. Tests that run in summer don't find this error.

```java
LocalDate date = LocalDate.of(2024, 12, 30);
System.out.println(date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)));
System.out.println(date.format(DateTimeFormatter.ofPattern("YYYY-MM-dd", Locale.US)));
```

```output
2024-12-30
2025-12-30
```

The second line shows the year 2025 for a day in December 2024, because this Monday already belongs to the first
week of the next year. The letter `Y` is only correct together with the week letters, for example in a pattern for
"week 1 of 2025".

## 9. Formatting

### Predefined formatters

The method `format(DateTimeFormatter)` of a date or time returns a `String`. The class `DateTimeFormatter` has
constants for standard formats. `ISO_LOCAL_DATE` gives `2024-03-05`, `BASIC_ISO_DATE` gives `20240305`, and
`ISO_INSTANT` formats an `Instant` with a `Z` at the end. The `toString` methods of `java.time` also produce ISO
text.

### Patterns

`DateTimeFormatter.ofPattern(text)` creates a formatter from letters. The number of equal letters sets the form:
`d` is the day without padding, `dd` always has two digits, `MMM` is a short month name and `MMMM` the full name.

| Letters | Meaning | Example |
|---|---|---|
| `yyyy` / `uuuu` | Year of era / proleptic year | `2024` |
| `M`, `MM`, `MMM`, `MMMM` | Month | `3`, `03`, `Mar`, `March` |
| `d`, `dd` / `D` | Day of month / day of year | `5`, `05` / `65` |
| `EEE`, `EEEE` | Day of week | `Tue`, `Tuesday` |
| `HH` / `hh` with `a` | Hour 0-23 / hour 1-12 with AM or PM | `14` / `02 PM` |
| `mm`, `ss` | Minute, second | `30`, `09` |
| `SSS` | Fraction of a second | `250` |
| `VV` / `z` | Zone ID / zone name | `Europe/Berlin` / `CET` |
| `XXX` / `xxx` | Offset, with or without `Z` for zero | `Z` / `+00:00` |

```java
LocalDateTime dateTime = LocalDateTime.of(2024, 3, 5, 14, 30);
DateTimeFormatter us =
        DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy hh:mm a", Locale.US);
DateTimeFormatter plain = DateTimeFormatter.ofPattern("dd.MM.yyyy 'at' HH:mm");
System.out.println(dateTime.format(us));
System.out.println(plain.format(dateTime));
```

```output
Tuesday, March 5, 2024 02:30 PM
05.03.2024 at 14:30
```

Normal text in a pattern has to be in single quotes, such as `'at'`, because letters without quotes are pattern
letters. Two single quotes, `''`, print one quote. The calls `dateTime.format(formatter)` and
`formatter.format(dateTime)` give the same result.

### Letters that are easy to confuse

Upper and lower case letters have different meanings in a pattern. `MM` is the month and `mm` the minute. `HH` is
the hour from 0 to 23, and `hh` is the hour from 1 to 12. With `hh:mm` and no `a`, the times 02:30 and 14:30 give
the same text. `dd` is the day of the month and `DD` is the day of the year. `SSS` is the fraction of the second
and `ss` the second.

```java
LocalDateTime dateTime = LocalDateTime.of(2024, 3, 5, 14, 30);
System.out.println(dateTime.format(DateTimeFormatter.ofPattern("yyyy-mm-dd")));
System.out.println(dateTime.format(DateTimeFormatter.ofPattern("hh:mm")));
```

```output
2024-30-05
02:30
```

The pattern `yyyy-mm-dd` prints the minute 30 where the month should be. For a `LocalDate` the same pattern throws
an `UnsupportedTemporalTypeException`, because a `LocalDate` has no minutes.

### Errors when a formatter is created or used

A wrong pattern fails when the formatter is created. `DateTimeFormatter.ofPattern("ddd")` throws an
`IllegalArgumentException`, because `d` can be used at most twice. An unknown letter or a quote without an end
throws the same exception. A correct pattern that doesn't fit the value fails later, in `format`:
`LocalDate.of(2024, 3, 5).format(DateTimeFormatter.ofPattern("HH:mm"))` throws an
`UnsupportedTemporalTypeException`.

An `Instant` can't be formatted with a pattern such as `yyyy-MM-dd` alone, because it has no year or day without a
time zone. The formatter needs a zone:

```java
DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(ZoneId.of("Asia/Tokyo"));
System.out.println(formatter.format(Instant.parse("2024-03-05T20:00:00Z")));
```

```output
2024-03-06 05:00
```

### Locale and localized styles

`ofPattern(text)` without a locale uses the default formatting locale of the JVM. The names of months and days then
depend on the computer. Text for other programs should use a fixed locale such as `Locale.ENGLISH`. The method
`withLocale(locale)` returns a copy of the formatter with another locale.

`DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)` chooses the order and the separators for the locale. The
styles are `FULL`, `LONG`, `MEDIUM` and `SHORT`. The exact text comes from the locale data of the JDK (CLDR), and
it can change between Java versions. For example, JDK 20 started to use a narrow no-break space before `AM` and
`PM` in localized English time formats. Programs should not parse such text or compare it in tests.

```java
LocalDate date = LocalDate.of(2024, 3, 5);
DateTimeFormatter medium = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);
System.out.println(date.format(medium.withLocale(Locale.US)));
System.out.println(date.format(medium.withLocale(Locale.GERMANY)));
```

```output
Mar 5, 2024
05.03.2024
```

The time styles `FULL` and `LONG` print a time zone. Formatting a `LocalDateTime` with
`ofLocalizedDateTime(FormatStyle.FULL)` therefore throws a `DateTimeException`. It works with a `ZonedDateTime`.

## 10. Parsing

### Parsing with a pattern

The static `parse(text, formatter)` method of each type reads text in a custom format. The text has to match the
whole pattern. If it doesn't, the method throws a `DateTimeParseException`, which is unchecked and a subclass of
`DateTimeException`. Its methods `getParsedString()` and `getErrorIndex()` tell which text failed and where.

```java
DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
System.out.println(LocalDate.parse("05.03.2024", formatter));
try {
    LocalDate.parse("5.3.2024", formatter);
} catch (DateTimeParseException e) {
    System.out.println(e.getParsedString() + " fails at " + e.getErrorIndex());
}
```

```output
2024-03-05
5.3.2024 fails at 0
```

The letters `dd` need exactly two digits when parsing, so `5.3.2024` fails at index 0. The pattern `d.M.yyyy`
accepts both `5.3.2024` and `05.03.2024`, because one letter accepts one digit or more.

### The type must fit the text

The parsed text must contain everything the type needs. `LocalDateTime.parse("05.03.2024", formatter)` throws a
`DateTimeParseException` if the pattern has only a date, because the time is missing. One solution is to parse a
`LocalDate` and call `atStartOfDay()`. In the other direction there is no problem: `LocalDate.parse` with a pattern
that also has a time reads the date and ignores the time.

### Impossible dates and the resolver style

A formatter from `ofPattern` uses `ResolverStyle.SMART`. It checks that the day is between 1 and 31, but if the
month is shorter, it uses the last day of the month. The date 31 February is accepted, which surprises many
programmers. With `ResolverStyle.STRICT` the text is rejected. With `ResolverStyle.LENIENT` the extra days roll
into the next month.

```java
DateTimeFormatter smart = DateTimeFormatter.ofPattern("dd.MM.uuuu");
System.out.println(LocalDate.parse("31.02.2024", smart));
DateTimeFormatter lenient = smart.withResolverStyle(ResolverStyle.LENIENT);
System.out.println(LocalDate.parse("31.02.2024", lenient));
try {
    LocalDate.parse("31.02.2024", smart.withResolverStyle(ResolverStyle.STRICT));
} catch (DateTimeParseException e) {
    System.out.println("strict: rejected");
}
```

```output
2024-02-29
2024-03-02
strict: rejected
```

A strict formatter needs the letters `uuuu` for the year. The letter `y` is the year of an era, and in strict mode
it is incomplete without the era (`G`). With the pattern `dd.MM.yyyy` and `ResolverStyle.STRICT`, even the correct
text `28.02.2024` throws a `DateTimeParseException`.

### Names, case and two-digit years

Parsing month names depends on the locale and is case-sensitive. With the pattern `d MMM yyyy` and
`Locale.ENGLISH`, the text `5 Mar 2024` is accepted and `5 mar 2024` is not. A `DateTimeFormatterBuilder` with
`parseCaseInsensitive()` accepts both:

```java
DateTimeFormatter formatter = new DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("d MMM yyyy")
        .toFormatter(Locale.ENGLISH);
System.out.println(LocalDate.parse("5 MAR 2024", formatter));
```

```output
2024-03-05
```

The call `parseCaseInsensitive()` has to come before the parts it should affect. The two letters `yy` are read as a
year from 2000 to 2099, so `05.03.99` with the pattern `dd.MM.yy` is 5 March 2099 and not 1999.

### Optional parts

Square brackets in a pattern mark an optional part. The pattern `yyyy-MM-dd HH:mm[:ss]` accepts text with and
without seconds. When such a formatter prints a value, it includes the optional part if the value has these fields.
A `LocalDateTime` always has seconds, so they are printed even if they are 0.

## 11. Time zones and offsets

### ZoneId and ZoneOffset

A `ZoneId` identifies a time zone, for example `ZoneId.of("America/New_York")`. A `ZoneOffset` is a fixed
difference from UTC, for example `ZoneOffset.of("+02:00")` or `ZoneOffset.ofHours(2)`. `ZoneOffset` is a subclass
of `ZoneId`, so an offset can be used where a zone is expected, but it never changes with the season. A
`ZoneOffset` is between -18:00 and +18:00. The constant for zero is `ZoneOffset.UTC`.

Region names usually have the form `Area/City` and come from the IANA time zone database, which is part of the JDK.
The names are case-sensitive. The set of all names is `ZoneId.getAvailableZoneIds()`. The call
`ZoneId.systemDefault()` returns the zone of the JVM, which normally comes from the operating system or from the
option `-Duser.timezone`.

An unknown region throws a `ZoneRulesException`, for example `ZoneId.of("Europe/Nowhere")`. The old class
`TimeZone` hides the same mistake: `TimeZone.getTimeZone("Europe/Nowhere")` returns the zone GMT without any error.
Short names such as `PST` are also not accepted by `ZoneId.of`, because many of them are ambiguous.

### Not every offset is a full hour

An offset can contain minutes. India uses `+05:30` and Nepal uses `+05:45`. Code that stores an offset as a number
of hours is therefore wrong. The method `ZoneOffset.getTotalSeconds()` returns the exact value in seconds, 20700
for Nepal.

### The offset of a zone at a moment

A `ZoneId` alone has no single offset. The offset depends on the moment, and the rules of the zone answer the
question:

```java
ZoneRules rules = ZoneId.of("America/New_York").getRules();
System.out.println(rules.getOffset(Instant.parse("2024-01-15T12:00:00Z")));
System.out.println(rules.getOffset(Instant.parse("2024-07-15T12:00:00Z")));
System.out.println(rules.isDaylightSavings(Instant.parse("2024-07-15T12:00:00Z")));
```

```output
-05:00
-04:00
true
```

New York is five hours behind UTC in January and four hours behind UTC in July, during daylight saving time.

### Converting between zones

`ZonedDateTime` has two methods to change the zone. `withZoneSameInstant(zone)` keeps the moment and changes the
local time. It answers the question "what time is it there?". `withZoneSameLocal(zone)` keeps the local time and
changes the moment. It corrects a value that was created with the wrong zone.

```java
ZoneId berlin = ZoneId.of("Europe/Berlin");
ZonedDateTime meeting = LocalDateTime.of(2024, 3, 5, 14, 0).atZone(berlin);
ZoneId tokyo = ZoneId.of("Asia/Tokyo");
System.out.println(meeting.withZoneSameInstant(tokyo));
System.out.println(meeting.withZoneSameLocal(tokyo));
```

```output
2024-03-05T22:00+09:00[Asia/Tokyo]
2024-03-05T14:00+09:00[Asia/Tokyo]
```

The first result is the same moment as 14:00 in Berlin. The second is eight hours earlier on the time line, because
14:00 comes earlier in Tokyo than in Berlin. For an `OffsetDateTime`, the similar methods are
`withOffsetSameInstant` and `withOffsetSameLocal`.

> Common mistake: calling `localDateTime.atZone(otherZone)` to convert a time to another zone. `atZone` only
> attaches a zone and keeps the clock time. A real conversion needs the original zone first:
> `localDateTime.atZone(from).withZoneSameInstant(to)`.

### Today depends on the zone

The current date is not the same everywhere. When it is 20:00 UTC on 5 March, it is already 6 March in Tokyo.
`LocalDate.now()` uses the default zone of the JVM. `LocalDate.now(zone)` makes the choice visible. A server that
decides whether an offer ends "today" should use the zone of the customer or of the shop, not its own.

## 12. Daylight saving time

### Gaps

When the clocks go forward in spring, some local times don't exist. In Berlin, on 31 March 2024, the clock jumped
from 02:00 to 03:00. If a program creates a `ZonedDateTime` with a local time in this gap, it gets no exception.
The time is moved forward by the length of the gap.

```java
ZoneId berlin = ZoneId.of("Europe/Berlin");
System.out.println(LocalDateTime.of(2024, 3, 31, 2, 30).atZone(berlin));
```

```output
2024-03-31T03:30+02:00[Europe/Berlin]
```

The time 02:30 didn't exist on that day, so the result is 03:30 with the summer offset `+02:00`. The method
`ZonedDateTime.ofStrict(localDateTime, offset, zone)` throws a `DateTimeException` in this case instead of moving
the time.

### Overlaps

When the clocks go back in autumn, one hour happens twice. In Berlin, on 27 October 2024, the times from 02:00 to
02:59 came first with the offset `+02:00` and then again with `+01:00`. For such a time, `atZone` and
`ZonedDateTime.of` choose the earlier offset, which is the summer time. The method `withLaterOffsetAtOverlap()`
changes to the second one.

```java
ZoneId berlin = ZoneId.of("Europe/Berlin");
ZonedDateTime first = LocalDateTime.of(2024, 10, 27, 2, 30).atZone(berlin);
ZonedDateTime second = first.withLaterOffsetAtOverlap();
System.out.println(first.getOffset() + " " + second.getOffset());
System.out.println(Duration.between(first, second));
System.out.println(berlin.getRules().getValidOffsets(first.toLocalDateTime()));
```

```output
+02:00 +01:00
PT1H
[+02:00, +01:00]
```

The two values show the same clock time 02:30, but one hour lies between them. `ZoneRules.getValidOffsets` returns
a list with one offset for a normal local time, two for an overlap and an empty list for a gap.

### One day is not always 24 hours

`ZonedDateTime` treats date units and time units differently. Date units, such as days and months, work on the
local time line: `plusDays(1)` keeps the clock time. Time units, such as hours, work on the real time line:
`plusHours(24)` adds exactly 24 hours.

```java
ZoneId berlin = ZoneId.of("Europe/Berlin");
ZonedDateTime start = LocalDateTime.of(2024, 3, 30, 12, 0).atZone(berlin);
System.out.println(start.plusDays(1).toLocalDateTime());
System.out.println(start.plusHours(24).toLocalDateTime());
System.out.println(Duration.between(start, start.plusDays(1)));
```

```output
2024-03-31T12:00
2024-03-31T13:00
PT23H
```

From noon to noon over the spring change only 23 hours pass, so 24 hours later the clock shows 13:00. The same
difference exists between `plus(Period.ofDays(1))` and `plus(Duration.ofDays(1))`. A daily alarm at the same clock
time needs `plusDays` or a `Period`.

A `LocalDateTime` knows nothing about these changes. `Duration.between` with two `LocalDateTime` values always
counts 24 hours per day. For the real time that passed, both values need their zone.

### The start of a day

A day usually starts at 00:00, but not in every zone on every day. In São Paulo, the clocks went forward at
midnight on 4 November 2018, so this day started at 01:00. The method `date.atStartOfDay(zone)` returns the first
valid time of the day. All moments of one day are then the range from `date.atStartOfDay(zone)`, included, to
`date.plusDays(1).atStartOfDay(zone)`, excluded.

### Zone rules can change

Governments change the rules for time zones and daylight saving time, sometimes only weeks before the change. The
JDK contains a copy of the time zone database, and it is updated with JDK updates. For an appointment in the future
it is safer to store the local date-time and the zone ID, for example `2027-06-10T09:00` and `Europe/Berlin`, than
only an `Instant`. If the rules change, 09:00 stays 09:00. For events in the past an `Instant` is enough.

## 13. Instants, epoch values and clocks

### Instant

An `Instant` is stored as seconds since the epoch, 1970-01-01T00:00:00Z, plus nanoseconds. It has no year, month or
hour fields. `Instant.EPOCH.get(ChronoField.HOUR_OF_DAY)` throws an `UnsupportedTemporalTypeException`. To read the
hour, the instant has to be converted with a zone first: `instant.atZone(zone).getHour()`.

An `Instant` supports units up to days, and one day is always 24 hours. `instant.plus(1, ChronoUnit.DAYS)` works,
but `instant.plus(1, ChronoUnit.WEEKS)` and `ChronoUnit.MONTHS` throw an `UnsupportedTemporalTypeException`.

### Seconds and milliseconds

Epoch values are plain numbers, and their unit isn't visible. Unix tools and many web services use seconds.
`System.currentTimeMillis()`, `Date.getTime()` and JavaScript use milliseconds. `Instant` has a factory method for
each: `ofEpochSecond` and `ofEpochMilli`.

```java
System.out.println(Instant.ofEpochSecond(1_700_000_000L));
System.out.println(Instant.ofEpochMilli(1_700_000_000L));
System.out.println(Instant.ofEpochMilli(1_700_000_000_123L).getEpochSecond());
```

```output
2023-11-14T22:13:20Z
1970-01-20T16:13:20Z
1700000000
```

The second line shows the usual symptom of a wrong unit: seconds that are read as milliseconds give a date in early
1970 instead of today. Milliseconds that are read as seconds give a year tens of thousands of years in the future.

An `int` with epoch seconds ends on 19 January 2038 at 03:14:07 UTC, because `Integer.MAX_VALUE` is reached. Epoch
values belong in a `long`.

Other types have epoch methods too. `LocalDate.toEpochDay()` returns the days since 1 January 1970, and
`LocalDate.ofEpochDay(0)` is `1970-01-01`. `LocalDateTime.toEpochSecond` needs a `ZoneOffset` argument, because the
number depends on the offset.

### Measuring elapsed time

`Instant.now()` and `System.currentTimeMillis()` read the clock of the system. This clock can be corrected while a
program runs, so the difference between two readings can be wrong, even negative. `System.nanoTime()` is made for
measuring elapsed time. Its value has no relation to a date, and only the difference between two calls in the same
JVM has a meaning.

### Clock and tests

Code that calls `LocalDate.now()` directly is hard to test, because the result changes every day. All `now` methods
have a version with a `Clock` parameter. A class can receive the `Clock` in its constructor. The application passes
`Clock.systemDefaultZone()` or `Clock.systemUTC()`, and a test passes a fixed clock.

```java
class Coupon {
    private final LocalDate lastDay;
    private final Clock clock;
    Coupon(LocalDate lastDay, Clock clock) { this.lastDay = lastDay; this.clock = clock; }
    boolean isValid() { return !LocalDate.now(clock).isAfter(lastDay); }
}
Clock fixed = Clock.fixed(Instant.parse("2024-03-05T23:30:00Z"), ZoneOffset.UTC);
LocalDate lastDay = LocalDate.of(2024, 3, 5);
System.out.println(new Coupon(lastDay, fixed).isValid());
Clock tokyo = fixed.withZone(ZoneId.of("Asia/Tokyo"));
System.out.println(new Coupon(lastDay, tokyo).isValid());
```

```output
true
false
```

A `Clock` gives the current instant and a zone. The fixed clock always returns 23:30 UTC on 5 March, so the coupon
is valid on its last day. The same instant in Tokyo is already 6 March, and the coupon has expired.

`Clock.offset(clock, duration)` returns a clock that is shifted by a fixed amount, which helps to test "tomorrow".
`Clock.tick(clock, duration)` returns a clock whose values are cut to full steps of the duration, for example full
minutes.

## 14. Old types, databases and JSON

### Converting Date and Calendar

The old classes have conversion methods, and the common way goes through `Instant`. `date.toInstant()` turns a
`java.util.Date` into an `Instant`, and `Date.from(instant)` goes back. To get a `LocalDate`, the program has to
choose a zone.

```java
Date old = new Date(1_709_679_600_000L);
Instant instant = old.toInstant();
System.out.println(instant);
System.out.println(LocalDate.ofInstant(instant, ZoneOffset.UTC));
System.out.println(LocalDate.ofInstant(instant, ZoneId.of("Asia/Tokyo")));
System.out.println(Date.from(instant).equals(old));
```

```output
2024-03-05T23:00:00Z
2024-03-05
2024-03-06
true
```

The same `Date` is 5 March in UTC and 6 March in Tokyo. If the wrong zone is used in this conversion, dates are
wrong by one day. `Date.from(instant)` also loses everything smaller than a millisecond.

A `GregorianCalendar` has the method `toZonedDateTime()` and the static method
`GregorianCalendar.from(zonedDateTime)`. A `TimeZone` has the method `toZoneId()`.

### The classes of java.sql

`java.sql.Date`, `java.sql.Time` and `java.sql.Timestamp` are subclasses of `java.util.Date`. `java.sql.Date` has
`toLocalDate()` and `valueOf(LocalDate)`. `Timestamp` has `toLocalDateTime()`, `toInstant()`,
`valueOf(LocalDateTime)` and `from(Instant)`. The inherited method `toInstant()` doesn't work for `java.sql.Date`,
because this class stands for a date without a time. The next code compiles but throws an
`UnsupportedOperationException`:

```java throws
java.sql.Date date = java.sql.Date.valueOf(LocalDate.of(2024, 3, 5));
System.out.println(date.toInstant());
```

Because the variable can have the type `java.util.Date`, this error often appears far away from the database code.
The correct call for a `java.sql.Date` is `date.toLocalDate()`.

### Dates in databases

Since JDBC 4.2 (Java 8), `java.time` values can be used directly. A program calls
`statement.setObject(1, localDate)` and `resultSet.getObject(1, LocalDate.class)` and doesn't need `java.sql.Date`.

| SQL type | Java type |
|---|---|
| `DATE` | `LocalDate` |
| `TIME` | `LocalTime` |
| `TIMESTAMP` | `LocalDateTime` |
| `TIMESTAMP WITH TIME ZONE` | `OffsetDateTime` |

`Instant` and `ZonedDateTime` are not in the list of types that JDBC 4.2 requires. Some drivers support them
anyway. A portable program converts an instant with `instant.atOffset(ZoneOffset.UTC)` before it writes the value.

The SQL type `TIMESTAMP` without a time zone stores only the clock time. For the moment when something happened,
the type with a time zone is safer. In PostgreSQL, `TIMESTAMP WITH TIME ZONE` stores the moment in UTC and does not
keep the original offset. If the zone of the user is important, it needs its own column.

Databases often store fewer digits than Java. PostgreSQL, for example, keeps microseconds, but an `Instant` has
nanoseconds. After saving and loading, a value may not be equal to the original. A program can cut the value first
with `instant.truncatedTo(ChronoUnit.MICROS)`.

### Dates in JSON

JSON has no type for dates. The usual solution is a string in ISO-8601 format: `"2024-03-05"` for a date and
`"2024-03-05T13:30:00Z"` for a moment. Such strings can be read in every language, and the `parse` methods of
`java.time` read them without a formatter. A number of epoch milliseconds is also possible, but people can't read
it, and the unit has to be documented.

A local format such as `03/05/2024` doesn't belong in an interface between programs. It means 5 March in the United
States and 3 May in many other countries. ISO dates have another advantage: for years with four digits, sorting the
text alphabetically gives the same order as sorting by date.
