#!/bin/bash
set -euo pipefail
# Contains modified Copernicus Sentinel data 2026. North-up 0.1 degree tiles.
src=$1
out=$2
mkdir -p "$out"
tmp=$(mktemp -d)
trap 'rm -f "$tmp/grid.tif"; rmdir "$tmp"' EXIT
gdalwarp -q -t_srs EPSG:4326 -te -82.1 37.9 -81.0 38.8 -ts 5610 4590 -r average "$src" "$tmp/grid.tif"
for y in {379..387}; do
  for x in {-821..-811}; do
    gdal_translate -q -of JPEG -co QUALITY=88 -srcwin $(((x+821)*510)) $(((387-y)*510)) 510 510 "$tmp/grid.tif" "$out/d_${y}_${x}.jpg" --config GDAL_PAM_ENABLED NO
  done
done
