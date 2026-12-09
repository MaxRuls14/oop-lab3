# OOP Lab 3 · The Car Station

This is a runnable Java reference for Part A and Track 1. The handout asks students to write the code they present and describe their own work in the report.

## Compile and run

Use JDK 17 or later. The `lib` directory includes the Apache-licensed Gson 2.10.1 JAR for JSON input, logs, and statistics.

In VS Code, open the whole `oop lab3` folder. Then open `src/lab3/Main.java` and select **Run Code** or **Run Java**. The default run uses `stations-good.conf`. The five rejected-car messages come from the bundled test data, and the summary shows the 12 cars that were served.

From a terminal in the project folder, pass a config filename to choose a scenario.

```sh
mkdir -p out
javac --release 17 -cp 'lib/*' -d out src/lab3/*.java
java -cp 'out:lib/*' lab3.Main stations-good.conf
java -cp 'out:lib/*' lab3.Main stations-broken.conf
java -cp 'out:lib/*' lab3.QueueDemo
```

The classpath separator is `;` on Windows. Console logs go to standard error. The program prints the JSON statistics to standard output, so use `> actual.json` to capture them. File logs append on each run. Relative input and log paths are resolved from the config's directory.

| Config | Total | Served | Rejected | Unserved |
| --- | ---: | ---: | ---: | ---: |
| `stations-good.conf` | 17 | 12 | 5 | 0 |
| `stations-broken.conf` | 17 | 4 | 5 | 8 |

`cars.txt` is a hand-checked example with all five malformed record types from the handout. The included `stats.json` is the expected output for that example and the good config. Station `east` uses the growing `array` queue. It can receive car 5 when `express` fills. Set `log.level = TRACE` to see the complete route.

Fuel, passenger, meal, and consumption totals describe cars that received service. The total input count includes served, rejected, and unserved cars.

## Change the log output

Edit the existing settings in a copy of `stations-good.conf` in the same directory, then run `lab3.Main` with that file. Keep the station lines and input setting.

```properties
log.level = TRACE
log.sinks = file
log.format = json
log.file = structured.log
log.async = true
```

Missing logging settings default to `INFO`, `console`, and the pattern `[%t] [%l] %n: %m`. If the file sink is selected without `log.file`, it uses `app.log`. The optional async sink preserves write order and drains at shutdown.

## Verify the results

`python3 tests/verify.py` compiles the Java code and exercises both configs in both input formats. It checks the sample, two independent seeded datasets, the three queues, and switching to JSON file logs via configuration alone.

To compare with the course generator, run it in a scratch directory. Use its `stats.json` as the expected values. The example below assumes you already compiled the classes.

```sh
lab3_dir="$PWD"
mkdir -p out/generator-check
cp stations-good.conf out/generator-check/
cd out/generator-check
python3 /path/to/course/generator.py --seed 42 --format lines --chaos 5
printf '\nseed = 42\n' >> stations-good.conf
java -cp "$lab3_dir/out:$lab3_dir/lib/*" lab3.Main stations-good.conf > actual.json
python3 - <<'PY'
import json
from pathlib import Path

expected = json.loads(Path("stats.json").read_text())
actual = json.loads(Path("actual.json").read_text())
assert {key: actual[key] for key in expected} == expected
assert actual["UNSERVED"] == 0
assert actual["SERVED"] == expected["TOTAL"] - expected["REJECTED"]
print("All generator statistics match.")
PY
```

For JSON input, generate with `--format json` (or omit `--format`) and set `input = cars.json`. The `seed` setting copies optional generator metadata into the summary. Car files do not provide that metadata in their records.

## Follow a car through the program

- `Main` picks a `CarReader` based on the configured file extension. Readers reject invalid records individually and return valid cars in order.
- `Dispatcher` tries stations in config order. After every `serve.every` valid dispatch attempts, including unserved cars, it drains all queues. It drains the final partial group at end of input.
- `StationFactory` supplies each `CarStation` with a `Queue<Car>`, a `Refuelable`, and a `Dineable`. A `NONE` station receives `NoDining`. Service implementations update one shared `Stats`.
- Station-specific configuration errors are logged and skipped. When no stations can be built, every valid car is reported as unserved. A missing config file or invalid global setting exits with a short error. The JSON reader expects an array of car objects. It rejects individual bad records, and malformed syntax across the document produces a file error.

The [reference report](Car-Station-Reference-Report.pdf) explains the interfaces, the Null Object, and the measured results. The handout specifies a PR from `lab-poly-track-1` in your Lab 1 repository and a PDF or DOCX report in the course portal.
