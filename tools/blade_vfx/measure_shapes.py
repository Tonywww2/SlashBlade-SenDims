"""Measure each blade model's shape for the blade trail (read-only on the instance).

Usage: python3 measure_shapes.py <minecraft dir> <blade_vfx_table.tsv> <out blade_shapes.tsv>

For every model used by the blade table (column 10, empty = slashblade:model/blade.obj) the "blade" group is
sampled over its faces and profiled along the same axis the game uses (direction of the vertex farthest from
the origin, projected range [min, max]). From the profile:

  edge   where the cutting edge starts, as a fraction of [min, max] from the hilt end: the end of the guard,
         found as the widest cross-section (in the thickness direction) in the hilt half. Models without a
         clear guard use 0.25; models whose guard the detector misreads are fixed by hand in FIX.
  trail  how much of the edge, counted from the tip, the trail ribbon covers. Wider blades (edge width /
         edge length) get a thicker trail: 0.78 + 4 * (ratio - 0.038), clamped to [0.65, 1.0].

gen_blades.py reads the result (third argument) and writes edge/trail into blades.json.
"""
import glob
import math
import statistics
import sys
import zipfile

MC, TABLE, OUT = sys.argv[1], sys.argv[2], sys.argv[3]

# Guards the detector misreads (decorations, curved blades, no clear guard), checked against side silhouettes.
FIX = {
    'named/roukan/model.obj': 0.34, 'named/bot_roukan/model.obj': 0.31,
    'pseudosword/emptyblade/emptyblade.obj': 0.39, 'pseudosword/vitex/vitex.obj': 0.25,
    'pseudosword/magicblade/magicblade.obj': 0.36, 'katana/redtassel_blade.obj': 0.22,
    'damnation/damnation.obj': 0.30, 'damnation/greatsword.obj': 0.25,
    'nameless/nameless_judgement.obj': 0.28, 'nameless/nameless_thunder.obj': 0.20,
    'zenith/zenith.obj': 0.36, 'icf/icf/model.obj': 0.30, 'icf/icfex/model.obj': 0.36, 'terra/terra.obj': 0.34,
    'named/hayate/hayate.obj': 0.22, 'named/ruined_sword/ruined_sword.obj': 0.30,
    'named/winchester/winchester.obj': 0.30, 'named/dissociator/dissociator_simple.obj': 0.30,
    'fluorescentbar/fluorescent_bar.obj': 0.20,
    'yakuman/celestial.obj': 0.34, 'yakuman/dragon.obj': 0.34, 'yakuman/jade.obj': 0.34,
    'yakuman/shadow.obj': 0.34, 'yakuman/solitary.obj': 0.34, 'yakuman/wind.obj': 0.34,
}
BINS = 64


def load_models(want):
    found = {}
    for f in glob.glob(MC + '/kubejs/assets/*/**/*.obj', recursive=True):
        rel = 'assets/' + f.replace('\\', '/').split('/kubejs/assets/')[1]
        if rel in want:
            found[rel] = open(f, encoding='utf-8', errors='ignore').read()
    for jar in glob.glob(MC + '/mods/*.jar'):
        try:
            z = zipfile.ZipFile(jar)
        except Exception:
            continue
        for n in z.namelist():
            if n in want and n not in found:
                found[n] = z.read(n).decode('utf-8', 'ignore')
    return found


def groups(text):
    vs, g, cur = [], {}, None
    for line in text.splitlines():
        if line.startswith('v '):
            vs.append(tuple(float(x) for x in line.split()[1:4]))
        elif line.startswith('g ') or line.startswith('o '):
            cur = line.split(None, 1)[1].strip() if len(line.split()) > 1 else None
            g.setdefault(cur, [])
        elif line.startswith('f ') and cur is not None:
            face = []
            for tok in line.split()[1:]:
                i = int(tok.split('/')[0])
                face.append(i - 1 if i > 0 else len(vs) + i)
            g[cur].append(face)
    return vs, g


def sample(vs, faces, n=4):
    out = []
    for f in faces:
        p0 = vs[f[0]]
        for k in range(1, len(f) - 1):
            p1, p2 = vs[f[k]], vs[f[k + 1]]
            for a in range(n + 1):
                for b in range(n + 1 - a):
                    c = n - a - b
                    out.append(tuple((p0[j] * a + p1[j] * b + p2[j] * c) / n for j in range(3)))
    return out


def profile(vs, faces):
    """Per-bin [width min, width max, thickness min, thickness max] along the blade axis."""
    pts = sample(vs, faces)
    far = max(pts, key=lambda v: v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
    length = math.sqrt(sum(c * c for c in far))
    a = [c / length for c in far]
    proj = [sum(p[k] * a[k] for k in range(3)) for p in pts]
    lo, hi = min(proj), max(proj)
    ref = [1, 0, 0] if abs(a[0]) < 0.9 else [0, 1, 0]
    e1 = [a[1] * ref[2] - a[2] * ref[1], a[2] * ref[0] - a[0] * ref[2], a[0] * ref[1] - a[1] * ref[0]]
    n1 = math.sqrt(sum(c * c for c in e1))
    e1 = [c / n1 for c in e1]
    e2 = [a[1] * e1[2] - a[2] * e1[1], a[2] * e1[0] - a[0] * e1[2], a[0] * e1[1] - a[1] * e1[0]]
    xy = []
    for p, t in zip(pts, proj):
        q = [p[k] - t * a[k] for k in range(3)]
        xy.append((sum(q[k] * e1[k] for k in range(3)), sum(q[k] * e2[k] for k in range(3))))
    # blade plane = main direction of the tip half's cross-sections
    mid = lo + 0.5 * (hi - lo)
    sel = [c for c, t in zip(xy, proj) if t >= mid] or xy
    mx = sum(c[0] for c in sel) / len(sel)
    my = sum(c[1] for c in sel) / len(sel)
    sxx = sum((c[0] - mx) ** 2 for c in sel)
    syy = sum((c[1] - my) ** 2 for c in sel)
    sxy = sum((c[0] - mx) * (c[1] - my) for c in sel)
    ang = 0.5 * math.atan2(2 * sxy, sxx - syy)
    u = (math.cos(ang), math.sin(ang))
    w = (-u[1], u[0])
    prof = [None] * BINS
    for (x, y), t in zip(xy, proj):
        b = min(BINS - 1, int((t - lo) / (hi - lo + 1e-9) * BINS))
        du, dw = x * u[0] + y * u[1], x * w[0] + y * w[1]
        p = prof[b]
        if p is None:
            prof[b] = [du, du, dw, dw]
        else:
            p[0], p[1], p[2], p[3] = min(p[0], du), max(p[1], du), min(p[2], dw), max(p[3], dw)
    return hi - lo, prof


def guard_end(path, prof):
    for k, v in FIX.items():
        if path.endswith(k):
            return v, 'fix'
    n = len(prof)
    th = [None if p is None else p[3] - p[2] for p in prof]
    cand = [(th[b], b) for b in range(int(0.05 * n), int(0.65 * n)) if th[b] is not None]
    if not cand:
        return 0.25, 'default'
    tmax, b = max(cand)
    tip = [t for t in th[int(0.7 * n):] if t is not None]
    if tmax > 2.5 * max(statistics.median(tip) if tip else 0, 1e-6):
        while b + 1 < n and (th[b + 1] is None or th[b + 1] > 0.5 * tmax):
            b += 1
        return (b + 1) / n, 'auto'
    return 0.25, 'default'


def main():
    want = {}
    for line in open(TABLE, encoding='utf-8'):
        r = line.rstrip('\n').split('\t')
        m = r[10] or 'slashblade:model/blade.obj'
        ns, p = m.split(':', 1)
        want.setdefault('assets/%s/%s' % (ns, p), []).append(r[0])
    found = load_models(want)
    out = ['# model\tlength\tedge\tedge_source\tedge_width\twidth_ratio\ttrail\tblades']
    for path, ids in sorted(want.items()):
        text = found.get(path)
        if text is None:
            print('missing model', path, ids, file=sys.stderr)
            continue
        vs, g = groups(text)
        if not g.get('blade'):
            print('no blade group', path, ids, file=sys.stderr)
            continue
        length, prof = profile(vs, g['blade'])
        edge, how = guard_end(path, prof)
        widths = [prof[b][1] - prof[b][0] for b in range(int(edge * BINS) + 1, BINS) if prof[b] is not None]
        width = statistics.median(widths) if widths else 0
        span = (1 - edge) * length
        ratio = width / span if span > 1e-6 else 0
        if length < 20:  # tiny or invisible models: treat as an ordinary katana
            ratio = 0.038
        trail = min(1.0, max(0.65, 0.78 + 4 * (ratio - 0.038)))
        out.append('\t'.join(map(str, (path, round(length, 1), round(edge, 3), how, round(width, 1),
                                       round(ratio, 3), round(trail, 2), ','.join(ids)))))
    open(OUT, 'w', encoding='utf-8', newline='\n').write('\n'.join(out) + '\n')
    print(len(out) - 1, 'models written to', OUT)


main()
