"""Build a viewport-independent lane index from the verified Atlas files."""
import gzip
from pathlib import Path
root=Path('app/src/main/assets/wv')
rows=sorted(row for f in (root/'atlas').glob('d_*.gz') for row in gzip.decompress(f.read_bytes()).splitlines() if row.startswith(b'L\t'))
if len(rows)!=821: raise ValueError('Incomplete Atlas snapshot')
(root/'lanes.tsv').write_bytes(b'\n'.join(rows)+b'\n')
