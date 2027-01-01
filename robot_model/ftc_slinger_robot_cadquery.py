"""
Parametric FTC slinger robot concept.

Run with CadQuery installed to create STEP files:
    python3 ftc_slinger_robot_cadquery.py

The model uses millimeters and is intended as an Onshape import starting point,
not a manufacturing-ready drivetrain.
"""

import cadquery as cq


OUT_STEP = "ftc_slinger_robot.step"


def box_part(size, loc):
    return cq.Workplane("XY").box(size[0], size[1], size[2]).translate(loc)


def cylinder_x(radius, length, loc):
    return (
        cq.Workplane("YZ")
        .circle(radius)
        .extrude(length)
        .translate((-length / 2.0, 0, 0))
        .translate(loc)
    )


def cylinder_y(radius, length, loc):
    return (
        cq.Workplane("XZ")
        .circle(radius)
        .extrude(length)
        .translate((0, -length / 2.0, 0))
        .translate(loc)
    )


def make_robot():
    black = cq.Color(0.02, 0.02, 0.025, 1)
    blue = cq.Color(0.02, 0.22, 0.78, 1)
    yellow = cq.Color(1.0, 0.77, 0.05, 1)
    dark = cq.Color(0.08, 0.08, 0.08, 1)
    metal = cq.Color(0.55, 0.58, 0.60, 1)
    bucket_color = cq.Color(0.0, 0.17, 0.55, 1)

    # Standard FTC-ish square base, comfortably inside 18 in.
    length = 450
    width = 450
    base_z = 70
    rail = 24
    wheel_diameter = 96
    wheel_width = 38

    asm = cq.Assembly(name="FTC_Rear_Slinger_Mecanum_Robot")

    # Open rail chassis.
    for y in (-width / 2 + rail / 2, width / 2 - rail / 2):
        asm.add(box_part((length, rail, rail), (0, y, base_z)), name=f"side_rail_{y:+.0f}", color=black)
    for x in (-length / 2 + rail / 2, width / 2 - rail / 2):
        asm.add(box_part((rail, width, rail), (x, 0, base_z)), name=f"cross_rail_{x:+.0f}", color=black)
    for x in (-150, 0, 150):
        asm.add(box_part((rail, width - 80, 18), (x, 0, base_z + 36)), name=f"center_cross_member_{x:+.0f}", color=black)

    # Blue top and side panels.
    asm.add(box_part((250, 300, 8), (-30, 0, base_z + 58)), name="blue_top_service_panel", color=blue)
    asm.add(box_part((12, width - 70, 80), (length / 2 + 4, 0, base_z + 28)), name="front_blue_bumper_panel", color=blue)
    asm.add(box_part((length - 100, 8, 70), (0, -width / 2 - 6, base_z + 25)), name="left_blue_side_panel", color=blue)
    asm.add(box_part((length - 100, 8, 70), (0, width / 2 + 6, base_z + 25)), name="right_blue_side_panel", color=blue)

    # 96 mm mecanum wheel placeholders with angled yellow rollers.
    wheel_x = length / 2 - 78
    wheel_y = width / 2 + 30
    wheel_z = wheel_diameter / 2
    for sx in (-1, 1):
        for sy in (-1, 1):
            x = sx * wheel_x
            y = sy * wheel_y
            asm.add(cylinder_y(wheel_diameter / 2, wheel_width, (x, y, wheel_z)), name=f"yellow_mecanum_wheel_{sx}_{sy}", color=yellow)
            for i, z_offset in enumerate((-28, -10, 10, 28)):
                roller = (
                    cq.Workplane("XY")
                    .box(14, wheel_width + 8, 10)
                    .rotate((0, 0, 0), (0, 0, 1), 35 * sx * sy)
                    .translate((x, y, wheel_z + z_offset))
                )
                asm.add(roller, name=f"dark_roller_{sx}_{sy}_{i}", color=dark)
            asm.add(cylinder_y(18, wheel_width + 6, (x, y, wheel_z)), name=f"black_wheel_hub_{sx}_{sy}", color=dark)

    # Rear ancient-sling style launcher: motor axle, arm, counterweight, and bucket.
    rear_x = -length / 2 - 20
    pivot_z = base_z + 150
    asm.add(box_part((24, 24, 180), (rear_x, -105, base_z + 82)), name="rear_left_upright", color=black)
    asm.add(box_part((24, 24, 180), (rear_x, 105, base_z + 82)), name="rear_right_upright", color=black)
    asm.add(cylinder_y(16, 250, (rear_x, 0, pivot_z)), name="slinger_motor_axle", color=metal)
    asm.add(box_part((62, 72, 58), (rear_x + 34, -150, pivot_z)), name="slinger_motor", color=metal)

    arm_angle = -35
    arm = (
        cq.Workplane("XY")
        .box(22, 250, 14)
        .translate((0, 125, 0))
        .rotate((0, 0, 0), (1, 0, 0), arm_angle)
        .translate((rear_x, 0, pivot_z))
    )
    asm.add(arm, name="rotating_slinger_arm", color=black)

    bucket = (
        cq.Workplane("XY")
        .box(64, 48, 36)
        .faces(">Z")
        .shell(-4)
        .translate((rear_x, 205, pivot_z - 150))
    )
    asm.add(bucket, name="blue_sling_bucket", color=bucket_color)
    asm.add(cylinder_x(24, 44, (rear_x, -72, pivot_z + 52)), name="yellow_counterweight", color=yellow)

    return asm


if __name__ == "__main__":
    robot = make_robot()
    robot.save(OUT_STEP)
    print(f"Wrote {OUT_STEP}")
