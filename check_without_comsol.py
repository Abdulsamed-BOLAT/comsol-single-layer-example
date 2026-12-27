"""Ring layer example, solved in plain Python (no COMSOL license needed).

Solves the same heat problem as ringLayer.java with a different method:
small cubes (finite volumes) and small explicit time steps.

    pip install numpy matplotlib
    python check_without_comsol.py

It prints the main numbers, checks that no heat is lost by the calculation,
and saves result.png. A run takes a few minutes.
"""
import numpy as np

# ----- Inputs (same values as ringLayer.java, SI units) -----
R_PLATE, H_PLATE = 15e-3, 5e-3
R_RING, W_RING, H_RING = 5e-3, 1.5e-3, 0.5e-3
P_LASER, ABSORB, R_SPOT, SPEED = 800.0, 0.4, 0.6e-3, 10e-3
T_RAMP, T_ROOM, T_MELT = 0.1, 25.0, 650.0
H_AIR, H_TABLE = 15.0, 1000.0
K, RHO, CP = 150.0, 2700.0, 900.0


def solve(cube=0.25e-3, t_end=8.0, t_picture=1.5):
    """Return time, highest temperature, energy error and the top view at t_picture."""
    n = 2 * round(R_PLATE / cube)
    n_ring = round(H_RING / cube)
    nz = n_ring + round(H_PLATE / cube)
    xy = (np.arange(n) + 0.5 - n / 2) * cube
    x, y = np.meshgrid(xy, xy, indexing="ij")
    r = np.hypot(x, y)

    # z index 0 is the top of the ring; True where there is metal
    metal = np.zeros((nz, n, n), bool)
    metal[:n_ring] = np.abs(r - R_RING) < W_RING / 2
    metal[n_ring:] = r < R_PLATE
    # links between neighbouring cubes: 1 if both are metal
    lz = (metal[1:] & metal[:-1]).astype(np.float32)
    lx = (metal[:, 1:] & metal[:, :-1]).astype(np.float32)
    ly = (metal[:, :, 1:] & metal[:, :, :-1]).astype(np.float32)

    on_ring = metal[0]
    top_plate = metal[n_ring] & ~on_ring
    plate = metal[-1]

    dt = 0.16 * cube**2 * RHO * CP / K
    steps = int(np.ceil(t_end / dt))
    dt = t_end / steps
    a = np.float32(K * dt / (RHO * CP * cube**2))
    b = dt / (RHO * CP * cube)
    t_on = 2 * np.pi * R_RING / SPEED

    T = np.zeros((nz, n, n), np.float32)          # temperature above room
    e_in = e_out = 0.0
    times, peaks, picture = [], [], None
    every = max(1, round(0.02 / dt))
    for s in range(steps + 1):
        t = s * dt
        angle = SPEED / R_RING * min(t, t_on)
        power = max(min(t / T_RAMP, (t_on - t) / T_RAMP, 1.0), 0.0)
        laser = np.zeros((n, n), np.float32)
        if power > 0:
            d2 = (x - R_RING * np.cos(angle))**2 + (y - R_RING * np.sin(angle))**2
            laser = power * 2 * ABSORB * P_LASER / (np.pi * R_SPOT**2) * np.exp(-2 * d2 / R_SPOT**2) * on_ring
        if s % every == 0 or s == steps:
            surface = T[0] + laser * cube / (2 * K)     # from cube centre to its top face
            times.append(t)
            peaks.append(max(float(surface.max()), float(T.max())) + T_ROOM)
        if picture is None and t >= t_picture:
            top = np.where(on_ring, T[0] + laser * cube / (2 * K), T[n_ring]) + T_ROOM
            picture = (xy * 1e3, np.where(plate, top, np.nan), t)
        if s == steps:
            break
        # heat through each kind of face [W/m^2]
        f_ring = laser - H_AIR * T[0] * on_ring
        f_top = -H_AIR * T[n_ring] * top_plate
        f_bot = -(H_TABLE + H_AIR) * T[-1] * plate
        e_in += float(laser.sum()) * cube**2 * dt
        e_out -= float((f_ring - laser).sum() + f_top.sum() + f_bot.sum()) * cube**2 * dt
        gz = a * (T[1:] - T[:-1]) * lz
        gx = a * (T[:, 1:] - T[:, :-1]) * lx
        gy = a * (T[:, :, 1:] - T[:, :, :-1]) * ly
        T[:-1] += gz; T[1:] -= gz
        T[:, :-1] += gx; T[:, 1:] -= gx
        T[:, :, :-1] += gy; T[:, :, 1:] -= gy
        T[0] += b * f_ring; T[n_ring] += b * f_top; T[-1] += b * f_bot

    stored = float(T.sum(dtype=np.float64)) * RHO * CP * cube**3
    return np.array(times), np.array(peaks), (e_in - e_out - stored) / e_in, picture


def draw(times, peaks, picture, name="result.png"):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    from matplotlib.colors import LinearSegmentedColormap
    ink, soft = "#0b0b0b", "#52514e"
    blues = LinearSegmentedColormap.from_list("blues", ["#cde2fb", "#6da7ec", "#2a78d6", "#184f95", "#0d366b"])
    plt.rcParams.update({"font.size": 10, "text.color": ink, "axes.labelcolor": soft,
                         "xtick.color": soft, "ytick.color": soft, "axes.edgecolor": "#c3c2b7"})
    fig, (p, q) = plt.subplots(1, 2, figsize=(11, 4.6), facecolor="#fcfcfb", layout="constrained")
    xy, top, t = picture
    im = p.pcolormesh(xy, xy, top.T, cmap=blues, vmin=T_ROOM)
    p.contour(xy, xy, np.nan_to_num(top.T, nan=T_ROOM), [T_MELT], colors="white", linewidths=1.5)
    p.set(aspect="equal", xlabel="x [mm]", ylabel="y [mm]", facecolor="#fcfcfb")
    p.set_title(f"Seen from above at {t:.1f} s (white line: melting limit)", loc="left", fontsize=11)
    fig.colorbar(im, ax=p, label="Temperature [°C]", shrink=0.9)
    q.plot(times, peaks, color="#2a78d6", lw=2)
    q.axhline(T_MELT, color=soft, lw=1, ls="--")
    q.text(times[-1], T_MELT + 25, "melting temperature", ha="right", color=soft)
    q.set(xlabel="Time [s]", ylabel="Highest temperature [°C]", xlim=(0, times[-1]), ylim=(0, None), facecolor="#fcfcfb")
    q.set_title("Highest temperature in the part", loc="left", fontsize=11)
    q.grid(axis="y", color="#e1e0d9", lw=0.8)
    q.spines[["top", "right"]].set_visible(False)
    fig.suptitle("Python calculation (not a COMSOL result)", x=0.01, ha="left", fontsize=12, weight="bold")
    fig.savefig(name, dpi=150)


if __name__ == "__main__":
    times, peaks, error, picture = solve()
    print(f"Highest temperature: {peaks.max():.0f} C at {times[peaks.argmax()]:.2f} s")
    print(f"Highest temperature at the end ({times[-1]:.0f} s): {peaks[-1]:.0f} C")
    print(f"Energy balance error: {100 * error:.3f} %")
    draw(times, peaks, picture)
    print("Saved result.png")
