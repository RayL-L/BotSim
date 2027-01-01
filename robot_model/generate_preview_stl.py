"""
Generate a lightweight visual STL preview of the FTC rear-slinger robot.

This does not replace the STEP model. It gives a quick inspectable mesh on
machines that do not have a STEP-capable CAD kernel installed.
"""

import math
from pathlib import Path


OUT = Path("ftc_slinger_robot_preview.stl")
TRIS = []


def tri(a, b, c):
    TRIS.append((a, b, c))


def add_box(cx, cy, cz, sx, sy, sz):
    x0, x1 = cx - sx / 2, cx + sx / 2
    y0, y1 = cy - sy / 2, cy + sy / 2
    z0, z1 = cz - sz / 2, cz + sz / 2
    v = [
        (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
        (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1),
    ]
    faces = [
        (0, 1, 2, 3), (4, 7, 6, 5), (0, 4, 5, 1),
        (1, 5, 6, 2), (2, 6, 7, 3), (3, 7, 4, 0),
    ]
    for a, b, c, d in faces:
        tri(v[a], v[b], v[c])
        tri(v[a], v[c], v[d])


def add_cylinder_y(cx, cy, cz, radius, length, segments=32):
    y0, y1 = cy - length / 2, cy + length / 2
    left = []
    right = []
    for i in range(segments):
        t = 2 * math.pi * i / segments
        x = cx + radius * math.cos(t)
        z = cz + radius * math.sin(t)
        left.append((x, y0, z))
        right.append((x, y1, z))
    for i in range(segments):
        j = (i + 1) % segments
        tri(left[i], right[i], right[j])
        tri(left[i], right[j], left[j])
        tri((cx, y0, cz), left[j], left[i])
        tri((cx, y1, cz), right[i], right[j])


def add_cylinder_x(cx, cy, cz, radius, length, segments=32):
    x0, x1 = cx - length / 2, cx + length / 2
    left = []
    right = []
    for i in range(segments):
        t = 2 * math.pi * i / segments
        y = cy + radius * math.cos(t)
        z = cz + radius * math.sin(t)
        left.append((x0, y, z))
        right.append((x1, y, z))
    for i in range(segments):
        j = (i + 1) % segments
        tri(left[i], left[j], right[j])
        tri(left[i], right[j], right[i])
        tri((x0, cy, cz), left[i], left[j])
        tri((x1, cy, cz), right[j], right[i])


def normal(a, b, c):
    ux, uy, uz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
    vx, vy, vz = c[0] - a[0], c[1] - a[1], c[2] - a[2]
    nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
    size = math.sqrt(nx * nx + ny * ny + nz * nz) or 1
    return nx / size, ny / size, nz / size


def write_stl():
    with OUT.open("w", encoding="ascii") as f:
        f.write("solid ftc_slinger_robot_preview\n")
        for a, b, c in TRIS:
            nx, ny, nz = normal(a, b, c)
            f.write(f"  facet normal {nx:.6f} {ny:.6f} {nz:.6f}\n")
            f.write("    outer loop\n")
            for p in (a, b, c):
                f.write(f"      vertex {p[0]:.3f} {p[1]:.3f} {p[2]:.3f}\n")
            f.write("    endloop\n  endfacet\n")
        f.write("endsolid ftc_slinger_robot_preview\n")


def build():
    length = 450
    width = 450
    base_z = 70
    rail = 24

    for y in (-width / 2 + rail / 2, width / 2 - rail / 2):
        add_box(0, y, base_z, length, rail, rail)
    for x in (-length / 2 + rail / 2, length / 2 - rail / 2):
        add_box(x, 0, base_z, rail, width, rail)
    for x in (-150, 0, 150):
        add_box(x, 0, base_z + 36, rail, width - 80, 18)

    add_box(-30, 0, base_z + 58, 250, 300, 8)
    add_box(length / 2 + 4, 0, base_z + 28, 12, width - 70, 80)
    add_box(0, -width / 2 - 6, base_z + 25, length - 100, 8, 70)
    add_box(0, width / 2 + 6, base_z + 25, length - 100, 8, 70)

    wheel_x = length / 2 - 78
    wheel_y = width / 2 + 30
    for sx in (-1, 1):
        for sy in (-1, 1):
            add_cylinder_y(sx * wheel_x, sy * wheel_y, 48, 48, 38)
            add_cylinder_y(sx * wheel_x, sy * wheel_y, 48, 18, 44, 24)

    rear_x = -length / 2 - 20
    pivot_z = base_z + 150
    add_box(rear_x, -105, base_z + 82, 24, 24, 180)
    add_box(rear_x, 105, base_z + 82, 24, 24, 180)
    add_cylinder_y(rear_x, 0, pivot_z, 16, 250)
    add_box(rear_x + 34, -150, pivot_z, 62, 72, 58)
    add_box(rear_x, 95, pivot_z - 75, 22, 250, 14)
    add_box(rear_x, 205, pivot_z - 150, 64, 48, 36)
    add_cylinder_x(rear_x, -72, pivot_z + 52, 24, 44)


if __name__ == "__main__":
    build()
    write_stl()
    print(f"Wrote {OUT}")
