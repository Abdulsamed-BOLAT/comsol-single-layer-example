# Ring layer: a small single-layer heating example for COMSOL

A round metal plate carries one thin, ring-shaped layer. A laser runs once around the ring.
The model shows how the layer heats up, melts and cools down.

Think of a hot pen tip drawing one circle on a cold coin: the spot under the tip is very hot,
while the rest of the coin warms up slowly.

## Files

| File | What it is |
|---|---|
| `ringLayer.java` | COMSOL model method that builds, solves and plots the model |
| `LICENSE` | MIT license |

## How to run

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

A separate, simple finite-volume calculation of the same problem gave a highest temperature of
roughly 1600 to 1800 °C under the laser, and about 90 °C in the whole part after 8 s.

## Status and limits

- **The method has not yet been run in COMSOL.** Please report any problem you find.
- It is a teaching example and has not been compared with an experiment.
- Material values are constant, round, aluminium-like numbers, not data for a real alloy.
- The layer is in place and dense from the start. There is no powder.
- Latent heat, melt flow, evaporation and radiation are left out.

## License

MIT. COMSOL Multiphysics is a trademark of COMSOL AB. This project is not affiliated with COMSOL AB.
