"""Exercise the OSM builder on a synthetic block. No user tracks or network."""
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess, sys, gzip, struct

builder = Path(__file__).resolve().parents[1]/'tools/streets.py'
with TemporaryDirectory() as tmp:
    src=Path(tmp)/'block.osm'
    dest=Path(tmp)/'data'
    src.write_text("""<osm version="0.6">
      <node id="1" lat="38.001" lon="-81.001"><tag k="addr:housenumber" v="14B"/></node>
      <node id="2" lat="38.001" lon="-80.999"><tag k="highway" v="crossing"/></node>
      <node id="3" lat="38.002" lon="-80.999"><tag k="entrance" v="main"/><tag k="access" v="private"/></node>
      <way id="4"><nd ref="1"/><nd ref="2"/><tag k="highway" v="residential"/><tag k="oneway" v="-1"/></way>
      <way id="5"><nd ref="2"/><nd ref="3"/><tag k="highway" v="residential"/><tag k="oneway" v="yes"/><tag k="oneway:conditional" v="no @ (Mo)"/></way>
      <way id="6"><nd ref="1"/><nd ref="2"/><nd ref="3"/><nd ref="1"/><tag k="building" v="yes"/><tag k="addr:housenumber" v="21"/></way>
    </osm>""")
    subprocess.run([sys.executable,builder,src,dest],check=True)
    files=sorted(dest.glob('*.xjs'))
    assert [f.stem for f in files]==['d_380_-810','d_380_-811']
    records=[]
    for path in files:
        with gzip.open(path) as f:
            assert f.read(4)==b'XJS1'
            while (kind:=f.read(1)[0])!=255:
                lat,lon,n=struct.unpack('>iiB',f.read(9))
                assert path.stem==f'd_{lat//100000}_{lon//100000}'
                records.append((kind,f.read(n).decode()))
    assert sorted(records)==[(30,'14B'),(30,'21'),(32,''),(36,'270'),(36,'270')],records
    print("PASS boundary, reverse direction, conditional exclusion, private entrance, node and footprint numbers")
