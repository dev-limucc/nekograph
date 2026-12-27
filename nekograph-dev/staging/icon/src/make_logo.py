"""Nekograph logo generator — black paper-plane + kitty ears, several styles.
Renders PNG previews (matplotlib) and writes clean SVGs. Monochrome black."""
import os, math
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Polygon, Circle, FancyBboxPatch, PathPatch
from matplotlib.path import Path

OUT = os.path.dirname(os.path.abspath(__file__))
BLACK = "#111111"

# ---- Paper plane geometry (unit square, points up-right) ----
NOSE      = np.array([0.98, 0.60])
TAILTOP   = np.array([0.02, 0.92])
WINGINNER = np.array([0.28, 0.44])
BELLYTIP  = np.array([0.44, 0.08])
PLANE = np.array([NOSE, TAILTOP, WINGINNER, BELLYTIP])
CREASE = np.array([NOSE, WINGINNER])           # internal fold line

def xf(pts, s=1.0, dx=0.0, dy=0.0):
    return pts * s + np.array([dx, dy])

def draw_plane(ax, s=1.0, dx=0.0, dy=0.0, color=BLACK, crease_color="white", crease=True, lw=0):
    P = xf(PLANE, s, dx, dy)
    ax.add_patch(Polygon(P, closed=True, facecolor=color, edgecolor=color, lw=lw, joinstyle="round"))
    if crease:
        C = xf(CREASE, s, dx, dy)
        ax.add_patch(Polygon(C, closed=False, fill=False, edgecolor=crease_color,
                             lw=max(2.2, 3.0*s), joinstyle="round", capstyle="round"))

def draw_plane_outline(ax, s=1.0, dx=0.0, dy=0.0, color=BLACK, lw=7):
    P = xf(PLANE, s, dx, dy)
    ax.add_patch(Polygon(P, closed=True, fill=False, edgecolor=color, lw=lw,
                         joinstyle="round", capstyle="round"))
    C = xf(CREASE, s, dx, dy)
    ax.add_patch(Polygon(C, closed=False, fill=False, edgecolor=color, lw=lw,
                         joinstyle="round", capstyle="round"))

def ear(center, half_w, height, tilt, color=BLACK, inner=None, ax=None):
    """Triangle ear at center, apex up with slight outward tilt."""
    cx, cy = center
    base_l = np.array([cx - half_w, cy])
    base_r = np.array([cx + half_w, cy])
    apex   = np.array([cx + tilt, cy + height])
    ax.add_patch(Polygon([base_l, base_r, apex], closed=True, facecolor=color, edgecolor=color, lw=0))
    if inner is not None:  # inner ear (negative space)
        f = 0.5
        il = base_l*(1-f) + apex*f + np.array([0.012,0])
        ir = base_r*(1-f) + apex*f - np.array([0.012,0])
        ia = base_l*0.15 + base_r*0.15 + apex*0.70
        ax.add_patch(Polygon([il, ir, ia], closed=True, facecolor=inner, edgecolor=inner, lw=0))

def new_ax(size=6):
    fig, ax = plt.subplots(figsize=(size, size), dpi=180)
    ax.set_aspect("equal"); ax.axis("off")
    ax.set_xlim(-0.14, 1.14); ax.set_ylim(-0.14, 1.20)
    fig.subplots_adjust(left=0, right=1, top=1, bottom=0)
    return fig, ax

def save(fig, name):
    for ext in ("png",):
        fig.savefig(os.path.join(OUT, f"{name}.{ext}"), transparent=True)
    plt.close(fig)

# ---------- Variant 1: Silhouette (plane + ears on top edge) ----------
def v1_silhouette():
    fig, ax = new_ax()
    ear((0.11, 0.90), 0.085, 0.17, -0.03, ax=ax)
    ear((0.30, 0.80), 0.085, 0.16,  0.03, ax=ax)
    draw_plane(ax, crease=True)
    save(fig, "v1_silhouette")

# ---------- Variant 2: App-badge (rounded square, knockout) ----------
def v2_badge():
    fig, ax = new_ax()
    ax.set_xlim(-0.16,1.16); ax.set_ylim(-0.16,1.16)
    ax.add_patch(FancyBboxPatch((0.0,0.0),1.0,1.0,
        boxstyle="round,pad=0,rounding_size=0.22", facecolor=BLACK, edgecolor="none", mutation_aspect=1))
    # knock out plane + ears in white
    ear((0.34,0.70),0.075,0.14,-0.02,color="white",ax=ax)
    ear((0.50,0.63),0.075,0.13, 0.02,color="white",ax=ax)
    draw_plane(ax, s=0.62, dx=0.19, dy=0.16, color="white", crease_color=BLACK, crease=True)
    save(fig, "v2_badge")

# ---------- Variant 3: Outline / line-art ----------
def v3_outline():
    fig, ax = new_ax()
    # ears as outlined triangles
    for c,hw,h,t in [((0.11,0.90),0.085,0.17,-0.03),((0.30,0.80),0.085,0.16,0.03)]:
        cx,cy=c
        tri=[(cx-hw,cy),(cx+hw,cy),(cx+t,cy+h)]
        ax.add_patch(Polygon(tri,closed=True,fill=False,edgecolor=BLACK,lw=7,joinstyle="round"))
    draw_plane_outline(ax, lw=7)
    save(fig, "v3_outline")

# ---------- Variant 4: Kitty (ears + whiskers + tail) ----------
def v4_kitty():
    fig, ax = new_ax()
    ax.set_xlim(-0.22,1.20); ax.set_ylim(-0.20,1.22)
    ear((0.11,0.90),0.085,0.17,-0.03,ax=ax)
    ear((0.30,0.80),0.085,0.16, 0.03,ax=ax)
    draw_plane(ax, crease=True)
    # whiskers (left of tail)
    for y0,y1 in [(0.74,0.80),(0.70,0.72),(0.66,0.64)]:
        ax.add_patch(Polygon([(-0.16,y1),(0.02,y0)],closed=False,fill=False,
                     edgecolor=BLACK,lw=4,capstyle="round"))
    # curly tail off the belly
    verts=[(0.50,0.06),(0.74,-0.10),(0.98,0.02),(0.92,0.20)]
    codes=[Path.MOVETO,Path.CURVE4,Path.CURVE4,Path.CURVE4]
    ax.add_patch(PathPatch(Path(verts,codes),fill=False,edgecolor=BLACK,lw=8,capstyle="round"))
    save(fig, "v4_kitty")

# ---------- Variant 5: Circle mono (cat head + ears + plane inside) ----------
def v5_circle():
    fig, ax = new_ax()
    ax.set_xlim(-0.16,1.16); ax.set_ylim(-0.16,1.24)
    ax.add_patch(Circle((0.5,0.5),0.5,fill=False,edgecolor=BLACK,lw=9))
    ear((0.24,0.90),0.10,0.17,-0.03,ax=ax)
    ear((0.76,0.90),0.10,0.17, 0.03,ax=ax)
    draw_plane(ax, s=0.60, dx=0.20, dy=0.18, crease=True)
    save(fig, "v5_circle")

variants = [("v1_silhouette",v1_silhouette),("v2_badge",v2_badge),
            ("v3_outline",v3_outline),("v4_kitty",v4_kitty),("v5_circle",v5_circle)]
for _,fn in variants: fn()

# ---------- Contact sheet ----------
import matplotlib.image as mpimg
fig, axes = plt.subplots(1,5, figsize=(20,4.6), dpi=150)
for ax,(name,_) in zip(axes,variants):
    img=mpimg.imread(os.path.join(OUT,f"{name}.png"))
    ax.imshow(img); ax.set_title(name,fontsize=15); ax.axis("off")
fig.patch.set_facecolor("white")
fig.tight_layout()
fig.savefig(os.path.join(OUT,"_contact_sheet.png"), facecolor="white")
plt.close(fig)
print("done:", [n for n,_ in variants])
