"""Extract the VGA palette from id Software's original GAMEPAL.OBJ locally."""
import argparse
import pathlib
import struct

def read_palette(raw):
    i = 0
    while i < len(raw):
        if len(raw) - i < 3:
            break
        kind, length = struct.unpack_from("<BH", raw, i)
        end = i + 3 + length
        if length < 1 or end > len(raw):
            raise ValueError("Invalid OMF record size")
        payload = raw[i + 3:end - 1]
        if kind == 0xA0 and len(payload) == 771 and payload[:3] == b"\x01\x00\x00":
            pal = payload[3:]
            if max(pal) > 63:
                raise ValueError("Unexpected VGA component")
            return pal
        i = end
    raise ValueError("No 768-byte palette record found")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("gamepal_obj", type=pathlib.Path)
    parser.add_argument("output", type=pathlib.Path)
    args = parser.parse_args()
    pal = read_palette(args.gamepal_obj.read_bytes())
    with args.output.open("xb") as f:
        f.write(pal)
