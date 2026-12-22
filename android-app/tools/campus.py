# python tools/campus.py map.osm   (requires shapely)
# https://api.openstreetmap.org/api/0.6/map?bbox=104.175,30.648,104.201,30.665
# © OpenStreetMap contributors, ODbL 1.0
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from shapely.geometry import Polygon, LineString
from shapely.ops import unary_union

root = ET.parse(sys.argv[1])
nodes = {n.get('id'): ((float(n.get('lon'))-104.175)*95850,
                       (30.663-float(n.get('lat')))*110870)
         for n in root.findall('node')}
ways = {w.get('id'): ([nodes[n.get('ref')] for n in w.findall('nd')],
                      {a.get('k'): a.get('v') for a in w.findall('tag')})
        for w in root.findall('way')}
zones = [Polygon(ways[m.get('ref')][0]) for m in
         root.find("relation[@id='13916992']").findall("member[@role='outer']")]
zones.append(Polygon(ways['972283394'][0]))
campus = unary_union(zones)
layers = []
def add(kind, geom, name=''):
    coords = geom.exterior.coords if kind not in (2,3) else geom.coords
    layers.append((kind, name, ' '.join(f'{x:.1f} {y:.1f}' for x,y in coords)))

for g in campus.geoms:
    add(0,g)
for wid,(pts,t) in ways.items():
    if len(pts)<2:
        continue
    line = LineString(pts)
    if 'highway' in t and t.get('tunnel')!='yes':
        cut = line.intersection(campus.buffer(55))
        for l in getattr(cut,'geoms',[cut]):
            if l.length>1:
                add(3 if t['highway'] in ('path','steps','footway','cycleway') else 2,l)
    elif line.is_ring and campus.covers(Polygon(pts).representative_point()):
        if 'building' in t:
            name = t.get('name','').replace('成都大学','')
            import re
            if wid == '972283396':  # southern wall of the 20 dormitory
                continue
            name = re.sub(r'(?:橙园|学生)([0-9]+)(?:号宿舍|舍)',r'\1栋',name)
            name = name.replace("号教学楼","教").replace("第九教学楼","9教")
            name = {'770793390':'体育馆','972283395':'健身中心',
                    '1316065520':'六食堂','1523561402':'社科楼',
                    '1523443629':'学术交流中心','1523443643':'训练馆'}.get(wid,name)
            name = {'5号食堂':'五食堂','4食堂':'四食堂','1食堂':'一食堂'}.get(name,name)
            add(4,Polygon(pts),name)
        elif t.get('natural')=='water':
            add(1,Polygon(pts),t.get('name','鹿鸣湖'))
        elif t.get('leisure') in ('pitch','track','park') or t.get('landuse')=='grass':
            add(1,Polygon(pts),'green')
from guide import supplement
supplement(add)
# Decorative planting along walking routes; these are not surveyed trees.
import random
from shapely.geometry import Point
rng = random.Random(22)
occupied = []
for kind,name,data in layers:
    nums = list(map(float,data.split()))
    points = list(zip(nums[::2],nums[1::2]))
    if kind in (1,4,6,8):
        occupied.append(Polygon(points).buffer(9))
    elif kind in (2,3):
        occupied.append(LineString(points).buffer(12))
garden = campus.buffer(-10).difference(unary_union(occupied))
trees = []
for i in range(4200):
    x,y = rng.uniform(100,2350),rng.uniform(100,1510)
    if garden.contains(Point(x,y)) and all((x-a)**2+(y-b)**2>290 for a,b in trees):
        trees.append((x,y))
layers.append((7,'',' '.join(f'{x:.1f} {y:.1f}' for x,y in trees)))
out = Path('app/src/main/assets')
out.mkdir(exist_ok=True)
(out/'campus.txt').write_text(''.join(f'{k}|{n}|{s}\n' for k,n,s in sorted(layers)),encoding='utf8')
