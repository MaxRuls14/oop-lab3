"""Compile once, then exercise the Java command with independent expected totals."""

import json
import os
import random
import subprocess
import tempfile
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
BAD_LINES = [
    "101 HYDROGEN PEOPLE false 50",
    "102 GAS null true 20",
    "103 GAS ROBOTS true -31",
    "104 ELECTRIC PEOPLE 16",
    "105 ELECTRIC PEOPLE true lots",
]
BAD_JSON = [
    dict(id=101, type="HYDROGEN", passengers="PEOPLE", isDining=False, consumption=50),
    dict(id=102, type="GAS", passengers=None, isDining=True, consumption=20),
    dict(id=103, type="GAS", passengers="ROBOTS", isDining=True, consumption=-31),
    dict(id=104, type="ELECTRIC", passengers="PEOPLE", consumption=16),
    dict(id=105, type="ELECTRIC", passengers="PEOPLE", isDining=True, consumption="lots"),
]


def java(command, *args, cwd=ROOT):
    return subprocess.run(
        [*command, *map(str, args)], cwd=cwd, capture_output=True, text=True, timeout=20
    )


def run(command, conf):
    result = java(command, "lab3.Main", conf)
    assert result.returncode == 0, (result.returncode, result.stderr)
    return json.loads(result.stdout), result.stderr


def expected(served, rejected, unserved, seed):
    fuels = ("ELECTRIC", "GAS")
    passengers = ("PEOPLE", "ROBOTS")
    dining = sum(car["isDining"] for car in served)
    return {
        "SEED": seed,
        "TOTAL": len(served) + rejected + unserved,
        "REJECTED": rejected,
        "SERVED": len(served),
        "UNSERVED": unserved,
        **{fuel: sum(car["type"] == fuel for car in served) for fuel in fuels},
        **{kind: sum(car["passengers"] == kind for car in served) for kind in passengers},
        "DINING": dining,
        "NOT_DINING": len(served) - dining,
        "DINING_BY": {
            kind: sum(car["isDining"] and car["passengers"] == kind for car in served)
            for kind in passengers
        },
        "CONSUMPTION": {
            fuel: sum(car["consumption"] for car in served if car["type"] == fuel)
            for fuel in fuels
        },
    }


def seed_cases(command, folder):
    for seed, chaos in [(42, 0), (2026, 5)]:
        rng = random.Random(seed)
        cars = [
            dict(
                id=i,
                type=rng.choice(["GAS", "ELECTRIC"]),
                passengers=rng.choice(["PEOPLE", "ROBOTS"]),
                isDining=rng.choice([True, False]),
                consumption=rng.randint(0, 80),
            )
            for i in range(1, 32)
        ]
        # The two surviving stations in the broken example have independent limits.
        eligible = []
        for start in range(0, len(cars), 5):
            batch = cars[start:start + 5]
            north = [
                c for c in batch
                if c["type"] == "ELECTRIC" and (not c["isDining"] or c["passengers"] == "PEOPLE")
            ]
            tiny = [c for c in batch if c["type"] == "GAS" and not c["isDining"]]
            eligible.extend(north[:2] + tiny[:1])
        lines = [
            f"{c['id']} {c['type']} {c['passengers']} {str(c['isDining']).lower()} {c['consumption']}"
            for c in cars
        ]
        # Insert malformed records inside the first batch. They must not affect service cadence.
        (folder / "cars.txt").write_text("\n".join(lines[:2] + BAD_LINES[:chaos] + lines[2:]))
        (folder / "cars.json").write_text(json.dumps(cars[:2] + BAD_JSON[:chaos] + cars[2:]))
        for case, served in [("good", cars), ("broken", eligible)]:
            conf = folder / f"stations-{case}.conf"
            template = (ROOT / conf.name).read_text()
            want = expected(served, chaos, len(cars) - len(served), seed)
            for suffix in ("txt", "json"):
                conf.write_text(template.replace("cars.txt", "cars." + suffix) + f"\nseed = {seed}\n")
                got, _ = run(command, conf)
                assert got == want, (seed, chaos, case, suffix, got, want)
            print(f"seed={seed} chaos={chaos} {case} txt+json: {json.dumps(want)}")


def hand_checked_example(command, folder):
    (folder / "cars.txt").write_text((ROOT / "cars.txt").read_text())
    for case in ("good", "broken"):
        conf = folder / f"stations-{case}.conf"
        conf.write_text((ROOT / conf.name).read_text())
        stats, logs = run(command, conf)
        assert stats["TOTAL"] == 17 and stats["REJECTED"] == 5, stats
        if case == "good":
            assert stats == json.loads((ROOT / "stats.json").read_text()), stats
            assert "[WARN] Dispatcher: Station express is full for car 5" in logs, logs
            assert "Station.east: Refueling gas car 5" in logs, logs
            assert (folder / "stations.log").read_text() == logs
        else:
            assert stats["SERVED"] == 4 and stats["UNSERVED"] == 8, stats
            assert stats["CONSUMPTION"] == {"ELECTRIC": 25, "GAS": 28}, stats
            events = [json.loads(line) for line in logs.splitlines()]
            assert any(e["level"] == "TRACE" and "car 12" in e["message"] for e in events)
            for text in ("teleport", "DIESEL", "capacity", "HYDROGEN", "passengers",
                         "negative", "5 fields", "lots", "No station"):
                assert any(e["level"] == "ERROR" and text in e["message"] for e in events), text
            assert (folder / "broken.log").read_text() == logs
        print(f"Hand-checked {case}: {json.dumps(stats)}")


def logging_and_config(command, folder):
    conf = folder / "logger.conf"
    (folder / "cars.txt").write_text('1 HYDROGEN"\\%l PEOPLE false 7\n2 GAS PEOPLE false 2\n')
    conf.write_text("station.one = GAS NONE linked\n")
    stats, log = run(command, conf)
    assert stats["SERVED"] == stats["REJECTED"] == 1, stats
    assert "WARN" in log and "log.sinks" in log and "using default" in log, log
    assert 'HYDROGEN"\\%l' in log, log

    conf.write_text(
        "log.format = json\nlog.sinks = file\nlog.async = true\nlog.level = TRACE\n"
        "station.one = GAS NONE array 1\n"
    )
    first, log = run(command, conf)
    second, _ = run(command, conf)
    assert first == second == stats and log == ""
    entries = [json.loads(line) for line in (folder / "app.log").read_text().splitlines()]
    assert sum('HYDROGEN"\\%l' in e["message"] for e in entries) == 2, entries
    assert sum(e["message"].startswith("Final stats") for e in entries) == 2, entries
    assert entries[-1]["message"].startswith("Final stats"), entries

    for settings, reason in [
        ("log.level = LOUD\n", "LOUD"),
        ("log.sinks = console, slack\n", "slack"),
        ("log.sinks = file\nlog.file = cars.txt\n", "log.file"),
        ("serve.every = 0\n", "serve.every"),
        ("input = missing.json\n", "missing.json"),
    ]:
        conf.write_text(settings + "station.one = GAS NONE linked\n")
        failed = java(command, "lab3.Main", conf)
        assert failed.returncode != 0 and reason in failed.stderr, failed
        assert "Exception in thread" not in failed.stderr and not failed.stdout, failed
    missing = java(command, "lab3.Main", folder / "does-not-exist.conf")
    assert missing.returncode != 0 and "does-not-exist.conf" in missing.stderr, missing
    assert "Exception in thread" not in missing.stderr, missing
    print("Checked config defaults, file append, JSON escaping and async shutdown.")


def queue_configuration(command, folder):
    conf = folder / "capacity.conf"
    (folder / "cars.txt").write_text("1 GAS PEOPLE false 7\n2 GAS PEOPLE false 2\n")
    conf.write_text(
        "serve.every = 1\n"
        "station.oversized = GAS NONE circular 2147483647\n"
        "station.one = GAS NONE circular 1\n"
    )
    stats, logs = run(command, conf)
    assert stats["SERVED"] == 2 and stats["UNSERVED"] == 0, stats
    assert "[ERROR]" in logs and "oversized" in logs and "capacity" in logs, logs
    print("Checked oversized station recovery and a custom service interval.")


def main():
    with tempfile.TemporaryDirectory(prefix="car station test ") as tmp:
        folder = Path(tmp)
        library = ROOT / "lib" / "*"
        sources = sorted((ROOT / "src" / "lab3").glob("*.java"))
        subprocess.run(
            ["javac", "--release", "17", "-Xlint:all", "-Werror", "-cp", str(library),
             "-d", str(folder), *map(str, sources)], check=True, cwd=ROOT
        )
        command = ["java", "-Xmx64m", "-cp", os.pathsep.join([str(folder), str(library)])]
        demo = java(command, "lab3.QueueDemo")
        assert demo.returncode == 0, demo.stderr
        print(demo.stdout.strip())
        hand_checked_example(command, folder)
        default_run = java(command, "lab3.Main", cwd=folder)
        assert default_run.returncode == 0, (default_run.returncode, default_run.stderr)
        assert json.loads(default_run.stdout) == json.loads((ROOT / "stats.json").read_text())
        seed_cases(command, folder)
        logging_and_config(command, folder)
        queue_configuration(command, folder)
        print("All checks passed.")


if __name__ == "__main__":
    main()
