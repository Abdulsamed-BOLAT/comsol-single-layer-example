# Ring layer: a small single-layer heating example for COMSOL and Python

A round metal plate carries one thin, ring-shaped layer. A laser runs once around the ring.
The model shows how the layer heats up, melts and cools down.

Think of a hot pen tip drawing one circle on a cold coin: the spot under the tip is very hot,
while the rest of the coin warms up slowly.

![Result of the Python calculation](result.png)

*Result of the Python calculation, not of COMSOL.*

## Files

| File | What it is |
|---|---|
| `ringLayer.java` | COMSOL model method that builds, solves and plots the model |
| `check_without_comsol.py` | The same problem solved in plain Python, no COMSOL license needed |
| `result.png` | Picture made by the Python file |
| `LICENSE` | MIT license |

## Run it without COMSOL

```
pip install numpy matplotlib
python check_without_comsol.py
```

It takes a few minutes, prints the main numbers and saves `result.png`.

## Run it in COMSOL

You need COMSOL Multiphysics with the Heat Transfer Module. The code targets version 6.1.

1. Open a **blank model**. The method deletes whatever is already in the open model.
2. Go to **Developer > New Method** and name it `ringLayer`.
3. Paste the contents of `ringLayer.java` and run the method.

## Main inputs

| Input | Value |
|---|---|
| Plate | radius 15 mm, thickness 5 mm |
| Layer | ring radius 5 mm, width 1.5 mm, thickness 0.5 mm |
| Laser | 800 W, 40 % absorbed, spot radius 0.6 mm |
| Speed | 10 mm/s, one turn in about 3.1 s |

All inputs are at the top of the method, so they are easy to change.

## What to expect

The Python calculation (0.25 mm cubes) gives:

| Quantity | Value |
|---|---|
| Highest temperature | about 1780 °C, near the end of the turn |
| Highest temperature after 8 s | about 91 °C |
| Energy balance error | below 0.01 % |

With smaller cubes (0.17 mm) the temperature under the laser changed by up to about 3 % in the first 1.5 s.
The small wobble in the curve comes from the cube size, not from the physics.

## Status and limits

- **The COMSOL method has not yet been run in COMSOL.** The Python file has been run. Please report any problem you find.
- It is a teaching example and has not been compared with an experiment.
- Material values are constant, round, aluminium-like numbers, not data for a real alloy.
- The layer is in place and dense from the start. There is no powder.
- Latent heat, melt flow, evaporation and radiation are left out.

## License

MIT. COMSOL Multiphysics is a trademark of COMSOL AB. This project is not affiliated with COMSOL AB.
