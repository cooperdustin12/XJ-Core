"""Validate one offline build and bind its inputs to a reviewable SHA-256."""
import hashlib
import json
from pathlib import Path
import struct
import sys


def check(ok, reason):
    if not ok:
        raise SystemExit(reason)


def manifest(folder, mode):
    check(mode in ("heartbeat", "gps"), "unknown program")
    files = {"0x0": "bootloader/bootloader.bin",
             "0x8000": "partition_table/partition-table.bin",
             "0x10000": "xj_bench.bin"}
    names = [*files.values(), "flash_args", "flasher_args.json", "sdkconfig", "xj_bench.elf"]
    data = {}
    for name in names:
        path = folder / name
        check(path.resolve().is_relative_to(folder), "external package member")
        data[name] = path.read_bytes()
        check(data[name], "empty " + name)
    cfg = data["sdkconfig"].decode().splitlines()
    for key in ("IDF_TARGET_ESP32S3", "ESP_CONSOLE_USB_SERIAL_JTAG", "ESPTOOLPY_FLASHSIZE_8MB",
                "SPIRAM", "SPIRAM_MODE_OCT", "PARTITION_TABLE_SINGLE_APP"):
        check("CONFIG_" + key + "=y" in cfg, "unexpected sdkconfig " + key)
    args = json.loads(data["flasher_args.json"])
    settings = {"flash_mode": "dio", "flash_freq": "80m", "flash_size": "8MB"}
    check(args["flash_files"] == files and args["flash_settings"] == settings, "flash map mismatch")
    lines = data["flash_args"].decode().strip().splitlines()
    check(lines[0].split() == "--flash_mode dio --flash_freq 80m --flash_size 8MB".split()
          and sorted(lines[1:]) == sorted(k + " " + v for k, v in files.items()), "flash arguments")
    table = data[files["0x8000"]]
    check(len(table) <= 4096 and table[96:98] == b"\xeb\xeb", "unexpected partition count")
    for pos, start, size in [(0, 0x9000, 0x6000), (32, 0xf000, 0x1000), (64, 0x10000, 0x100000)]:
        check(struct.unpack_from("<II", table, pos + 4) == (start, size), "partition layout")
    check(table[64:68] == b"\xaa\x50\0\0", "factory app missing")
    app = data[files["0x10000"]]
    boot = data[files["0x0"]]
    check(len(app) <= 0x100000 and len(boot) <= 0x8000, "image too large")
    for image in (app, boot):
        check(image[0] == 0xe9 and image[12:14] == b"\x09\0", "expected ESP32-S3")
    check(app[48:80].split(b"\0")[0] == ("H1.5-" + mode).encode(), "wrong image")
    return "".join(f"{hashlib.sha256(data[n]).hexdigest()}  {n}\n" for n in sorted(data)).encode()


if __name__ == "__main__":
    root = Path(sys.argv[1]).resolve()
    listing = manifest(root, sys.argv[2])
    digest = hashlib.sha256(listing).hexdigest()
    path = root / "SHA256SUMS"
    if len(sys.argv) == 3:
        with path.open("xb") as out:
            out.write(listing)
    else:
        check(len(sys.argv) == 4 and digest == sys.argv[3] and path.read_bytes() == listing,
              "package differs from reviewed digest")
    print(sys.argv[2], digest)
