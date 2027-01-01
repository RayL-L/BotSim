# FTC Rear Slinger Robot Model

This folder contains a first-pass CAD concept for your FTC robot:

- Standard FTC-sized mecanum chassis footprint, about 450 mm square
- 96 mm mecanum wheel placeholders
- Black frame rails
- Blue side/top/front panels
- Rear mounted ancient-sling style launcher with a motor axle, rotating arm, bucket, and counterweight

## Best Onshape Path

Use `ftc_slinger_robot_cadquery.py` to generate a STEP file, then import the STEP file into Onshape.

On a machine with CadQuery installed:

```bash
python3 ftc_slinger_robot_cadquery.py
```

That writes:

```text
ftc_slinger_robot.step
```

## Preview File

I also included a lightweight STL preview generator:

```bash
python3 generate_preview_stl.py
```

The preview is useful for checking the overall robot shape, but `ftc_slinger_robot.step` is the better starting point for Onshape.
