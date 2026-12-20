"""Exercise the package guard with incomplete, reordered and modified index bytes."""
from pathlib import Path
from street_assets import verify_lane_index

class Fixture:
    def __init__(self):
        self.root=Path('app/src/main/assets')
        self.data=(self.root/'wv/lanes.tsv').read_bytes()
    def read(self,name):
        if name=='assets/wv/lanes.tsv':
            return self.data
        return (self.root/name.removeprefix('assets/')).read_bytes()

fixture=Fixture()
files=['assets/wv/atlas/'+p.name for p in (fixture.root/'wv/atlas').glob('d_*.gz')]
verify_lane_index(fixture,files)
good=fixture.data
rows=good.splitlines(keepends=True)
for altered in (b'',good[:-1],b''.join(rows[::-1]),good.replace(b'L',b'X',1),good+rows[0]):
    fixture.data=altered
    try:
        verify_lane_index(fixture,files)
    except ValueError as exc:
        assert str(exc)=='Independent lane index'
    else:
        raise AssertionError('Invalid lane index accepted')
print('PASS complete index and five invalid index fixtures')
