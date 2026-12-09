# Car Station — OOP Lab 3

Java 17 implementation of the Car Station assignment (Part A, Track 1). It reads car records from text or JSON, routes cars through configured stations, records service statistics, and writes configurable logs.

## Requirements

- JDK 17 or newer
- Python 3.10 or newer to run the verification script
- Gson 2.10.1 is included in `lib/` for JSON parsing

## Build and run

Run these commands from the `oop-lab3` directory. The good configuration serves 12 valid cars; the broken configuration demonstrates station validation and unserved cars.

### Windows PowerShell

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac --release 17 -cp "lib/*" -d out (Get-ChildItem src/lab3 -Filter *.java | ForEach-Object { $_.FullName })
java -cp "out;lib/*" lab3.Main stations-good.conf
java -cp "out;lib/*" lab3.Main stations-broken.conf
java -cp "out;lib/*" lab3.QueueDemo
```

### macOS or Linux

```sh
mkdir -p out
javac --release 17 -cp 'lib/*' -d out src/lab3/*.java
java -cp 'out:lib/*' lab3.Main stations-good.conf
java -cp 'out:lib/*' lab3.Main stations-broken.conf
java -cp 'out:lib/*' lab3.QueueDemo
```

The program writes its JSON summary to standard output and console logs to standard error. To save the summary, append `> actual.json` to a run command. File logs append to their configured file. Relative input and log paths are resolved from the directory containing the config file.

| Configuration | Input cars | Served | Rejected | Unserved |
| --- | ---: | ---: | ---: | ---: |
| `stations-good.conf` | 17 | 12 | 5 | 0 |
| `stations-broken.conf` | 17 | 4 | 5 | 8 |

`cars.txt` contains five intentionally malformed records. `stats.json` is the expected summary for that input with `stations-good.conf`. Station `east` has a growing array queue and can take car 5 when `express` is full. Fuel, passenger, dining, and consumption totals include served cars only; `TOTAL` counts served, rejected, and unserved cars.

## Configure logging

Copy a station config and adjust its logging settings. Keep the station and input entries in the copy.

```properties
log.level = TRACE
log.sinks = file
log.format = json
log.file = structured.log
log.async = true
```

Defaults are `INFO`, `console`, and `[%t] [%l] %n: %m`. The file sink uses `app.log` when `log.file` is omitted. The optional asynchronous sink preserves line order and drains pending writes during shutdown.

## Verify the project

From the project directory:

```powershell
py tests/verify.py
```

On macOS or Linux, use `python3 tests/verify.py`. The script compiles with Java 17, `-Xlint:all`, and `-Werror`. It checks the bundled example, deterministic seeded text and JSON inputs, all three queue implementations, config errors, log formatting, and asynchronous shutdown.

To compare with the course generator, run it in a scratch directory and use its `stats.json` as the expected result. For example, after compiling:

```sh
lab3_dir="$PWD"
mkdir -p out/generator-check
cp stations-good.conf out/generator-check/
cd out/generator-check
python3 /path/to/course/generator.py --seed 42 --format lines --chaos 5
printf '\nseed = 42\n' >> stations-good.conf
java -cp "$lab3_dir/out:$lab3_dir/lib/*" lab3.Main stations-good.conf > actual.json
```

For JSON, generate with `--format json` (or omit `--format`) and set `input = cars.json` in the config. A `seed` config entry adds generator metadata to the summary; it is not read from individual car records.

## Design overview

- `Main` reads settings and chooses a reader from the configured input extension. `LinesCarReader` and `JsonCarReader` reject malformed records individually; invalid JSON syntax fails the input file.
- `Dispatcher` tries stations in config order. After each `serve.every` valid dispatch attempts, including unserved cars, it drains the station queues. It drains the final partial group at end of input.
- `StationFactory` assembles each `CarStation` from a queue, a `Refuelable`, and a `Dineable`. `NoDining` is the Null Object for stations without meal service.
- `LoggerFactory` creates the configured formatter and sinks. `MultiSink` sends the same line to each selected sink; `AsyncSink` preserves write order and waits for pending writes at shutdown.
- Invalid station entries are logged and skipped. If no usable station remains, valid cars are counted as unserved. Invalid global settings or missing required files end the run with a short error.

See [implementation notes](Car-Station-Reference-Report.pdf) for the class map, queue behavior, verified scenarios, and a reflection prompt. Complete the reflection from your own experience before submitting a report.
