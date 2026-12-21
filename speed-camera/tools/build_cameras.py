"""Builds cameras.json from NZTA's text.

Usage: build_cameras.py LIST.txt OUT.json
LIST.txt is the copied text of NZTA's "Fixed safety camera locations" page.
Zone data is typed from NZTA's "Average speed camera information" PDF (October 2026).
"""
import json, math, re, sys

# The PDF prints the two Kaitaia lengths the wrong way round; they are swapped back here.
# name, detection point 1, detection point 2, length in metres, speed limits
ZONES = [
    ("Kaitaia-Awaroa Road", (-35.129266, 173.250308), (-35.154492, 173.230805), 3505, [60, 80]),
    ("Kaitaia-Awaroa Road", (-35.160727, 173.211722), (-35.171628, 173.159826), 5178, [60, 80]),
    ("Kahikatea Flat Road", (-36.640449, 174.563680), (-36.643284, 174.630991), 6720, [80]),
    ("Pine Valley Road", (-36.632863, 174.617711), (-36.625896, 174.648477), 2884, [80]),
    ("Glenbrook Road West", (-37.174995, 174.788905), (-37.188850, 174.766415), 2711, [80]),
    ("Glenbrook Road East", (-37.167035, 174.809910), (-37.143145, 174.874993), 6566, [80]),
    ("East Coast Road", (-36.675320, 174.686719), (-36.693997, 174.707689), 3045, [80]),
    ("Whitford Road", (-36.922722, 174.933333), (-36.944883, 174.959249), 4179, [60]),
    ("Matakana Road", (-36.381615, 174.662691), (-36.367671, 174.707154), 4889, [80]),
    ("State Highway 2, Matata", (-37.835069, 176.598276), (-37.878361, 176.727478), 12490, [100]),
    ("State Highway 5, Tumunui", (-38.180347, 176.250107), (-38.303780, 176.368684), 18442, [100]),
    ("State Highway 2, Pokeno", (-37.227051, 175.025594), (-37.216642, 175.094803), 6783, [90]),
    ("State Highway 26, Hamilton to Morrinsville", (-37.672783, 175.480668), (-37.779990, 175.396820), 14672, [100]),
    ("State Highway 2, Te Hauke to Pakipaki", (-39.700150, 176.793465), (-39.776213, 176.686639), 12718, [100]),
    ("State Highway 1, Hunterville to Bulls", (-40.168537, 175.391248), (-39.954857, 175.561941), 30865, [50, 100]),
    ("State Highway 1, Sanson to Foxton", (-40.226727, 175.418006), (-40.451241, 175.294572), 27412, [100]),
    ("State Highway 2, Upper Hutt", (-41.106998, 175.098010), (-41.090378, 175.138224), 4083, [50, 70, 80]),
    ("State Highway 8, Tekapo", (-44.000900, 170.440569), (-44.184029, 170.309850), 25515, [100]),
    ("State Highway 8, Twizel", (-44.193461, 170.121531), (-44.238260, 170.116404), 5008, [100]),
    ("State Highway 1, Allanton to Waihola", (-45.923585, 170.254716), (-46.020909, 170.098582), 16653, [50, 100]),
    ("State Highway 6, Kingston", (-45.339624, 168.722512), (-45.619053, 168.461423), 45742, [80, 100]),
]

def metres(a, b):
    p1, p2 = math.radians(a[0]), math.radians(b[0])
    h = math.sin((p2 - p1) / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(math.radians(b[1] - a[1]) / 2) ** 2
    return 12742000 * math.asin(math.sqrt(h))

def parse(text):
    start = text.index("Northland\nSuburb")
    end = text.index("\nAbout\n", start)
    body = re.sub(r"\n\n(?=Average speed)", "\t", text[start:end])
    row = re.compile(r"^([^\t\n]+)\t([^\t\n]+)\t(Spot speed|Red light|Average speed)\t\s*(-?[\d.]+)[,\s]+(-?[\d.]+)", re.M)
    return [dict(suburb=s.strip(), name=n.strip(), type=t, lat=float(a), lon=float(o))
            for s, n, t, a, o in row.findall(body)]

def main(src, out):
    rows = parse(open(src, encoding="utf-8").read())
    kinds = {"Spot speed": "SPOT", "Red light": "RED_LIGHT"}
    cameras = [dict(r, type=kinds[r["type"]]) for r in rows if r["type"] in kinds]
    avg = [(r["lat"], r["lon"]) for r in rows if r["type"] == "Average speed"]
    zones = []
    for name, a, b, length, limits in ZONES:
        for p in (a, b):
            gap = min(metres(p, c) for c in avg)
            if gap > 100:
                print(f"note: {name}: detection point {p} is {gap:.0f} m from the nearest listed camera")
        if metres(a, b) > length:
            print(f"WARNING: {name}: straight line {metres(a, b):.0f} m is longer than road length {length} m")
        zones.append(dict(name=name, a=dict(lat=a[0], lon=a[1]), b=dict(lat=b[0], lon=b[1]),
                          lengthM=length, limits=limits))
    count = lambda t: sum(r["type"] == t for r in rows)
    print("spot", count("Spot speed"), "red", count("Red light"), "average", len(avg), "zones", len(zones))
    json.dump(dict(source="NZ Transport Agency Waka Kotahi", updated="2026-10-01", cameras=cameras, zones=zones),
              open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)

if __name__ == "__main__":
    main(*sys.argv[1:])
