# XJ Drive Local 0.13.2 (54) · West Virginia road coverage

At middle zoom, Explore and Drive now include named local roads from the existing detailed map. Zoom in to see street names sooner. Drive displays the phone's reported horizontal accuracy in meters and a scaled circle around a live fix. This is phone uncertainty only. Position sampling, routing, destination data and the GPS freshness gate are unchanged.

**Explore → Layers → Explore · Census road gaps (unverified)** enables a separate comparison at detail zoom. Dashed violet lines with question-mark labels indicate differences from 2025 Census data. The switch starts off. These lines are absent from Drive guidance, search and the routing graph. They may include obsolete alignments, private roads or source errors. Never infer connectivity or permission from them.

## What the audit measured

The 48 intermediate tiles carry 75,645 distinct simplified named local segments of at least 65 m from the detailed map. Geometry is simplified at approximately 12 m. Detailed tiles retain the original points. Coverage at the widest state view is unchanged.

The comparison samples named S1100, S1200 and S1400 Census lines at up to 20 m spacing. A sample counts as nearby when a packaged path or road lies within approximately 35 m. The distance approximation uses 87,000 m per longitude degree and 111,200 m per latitude degree. Parallel roads, trails and duplicates can inflate agreement. Reference length includes overlapping lines and aliases. Lengths are approximate and cannot establish topology, address validity, access, road identity, GPS precision or percent complete.

Across 55 counties, 96.25% of roughly 132,332 reference km were near a packaged line. The 703 detailed comparison tiles contain 9,095 unmatched runs of at least 120 m, about 3,998 reference km before deduplication. Review Hampshire, Mingo and Lincoln first by low proximity. Kanawha has the most runs. Verify individual candidates against current public road data and field observations before changing any navigation graph.

The inventory assigns points and segment midpoints to the interiors of generalized 2024 county outlines. Narrow borders, extract margins and shared boundaries affect counts. Of 41,785 searchable records, 41,274 fell inside those shapes. Street numbers can overlap records. POIs count labeled base features with a category separator, excluding the separate directory. The comparison cannot establish business completeness.

## Reproduction

Use the build 53 [Atlas bundle](ATLAS.md) with the pinned December 13 basemap and December 17 street data. Map data © OpenStreetMap contributors, [ODbL](https://www.openstreetmap.org/copyright). Source and comparison lines stay separate in assets/wv/roads. Reference files come from the [2025 Census TIGER/Line county roads](https://www.census.gov/cgi-bin/geo/shapefiles/index.php?layergroup=Roads&year=2025) and [2024 Census cartographic county boundaries](https://www2.census.gov/geo/tiger/GENZ2024/shp/cb_2024_us_county_500k.zip).

Run in android with Python 3, NumPy, pyshp 2.3.1 and Shapely 2.2.0. Use a fresh output directory. Store the boundary ZIP at $WORK/counties.zip and road files at $WORK/roads25/001.zip through 109.zip, odd numbers only. Use a separate working copy for regeneration. The APK audit checks every road file against the pinned index.

```sh
mkdir -p "$WORK/roads25"
for f in $(seq -w 1 2 109); do
  curl -fSL "https://www2.census.gov/geo/tiger/TIGER2025/ROADS/tl_2025_54${f}_roads.zip" -o "$WORK/roads25/$f.zip"
done
python tools/road_coverage.py "$WORK"
python tools/road_report.py "$WORK/counties.zip" coverage.html
```

ROAD_COVERAGE.csv and the interactive local report contain aggregate results. The interactive map links to county rows. Android checks include a Montgomery and Smithers area render at intermediate scale and a synthetic isolated comparison line. Verify frame times, battery, road alignments and fix recovery on a phone before release.

## County comparison

| County | Within 35 m | Review km | Runs | Named segments | Addresses | Signals | Crossings | Lanes |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Barbour | 96.67% | 55.66 | 144 | 1054 | 11 | 5 | 7 | 8 |
| Berkeley | 98.47% | 31.69 | 100 | 4501 | 3870 | 76 | 38 | 36 |
| Boone | 94.47% | 68.25 | 142 | 1332 | 40 | 10 | 18 | 0 |
| Braxton | 97.07% | 58.64 | 144 | 1151 | 30 | 0 | 13 | 0 |
| Brooke | 98.9% | 6.28 | 18 | 1288 | 47 | 73 | 197 | 19 |
| Cabell | 97.76% | 47.45 | 133 | 4850 | 2906 | 202 | 2755 | 326 |
| Calhoun | 97.27% | 38.85 | 92 | 458 | 3 | 0 | 0 | 0 |
| Clay | 96.26% | 53.17 | 136 | 592 | 3 | 0 | 3 | 0 |
| Doddridge | 94.87% | 79.59 | 165 | 675 | 8 | 6 | 5 | 4 |
| Fayette | 96.65% | 81.31 | 193 | 2827 | 349 | 21 | 36 | 4 |
| Gilmer | 97.59% | 36.02 | 79 | 964 | 607 | 1 | 41 | 0 |
| Grant | 95.55% | 55.12 | 106 | 700 | 15 | 3 | 11 | 0 |
| Greenbrier | 95.63% | 154.23 | 280 | 2338 | 175 | 13 | 3 | 13 |
| Hampshire | 93.55% | 167.53 | 391 | 1848 | 343 | 1 | 34 | 0 |
| Hancock | 98.83% | 6.95 | 30 | 1307 | 971 | 78 | 134 | 0 |
| Hardy | 94.87% | 115.41 | 230 | 1084 | 43 | 5 | 13 | 2 |
| Harrison | 95.66% | 91.89 | 229 | 4302 | 412 | 87 | 252 | 12 |
| Jackson | 95.18% | 125.35 | 284 | 1462 | 74 | 10 | 19 | 7 |
| Jefferson | 99.57% | 4.18 | 18 | 3331 | 1023 | 42 | 356 | 4 |
| Kanawha | 95.2% | 261.54 | 642 | 9376 | 17745 | 497 | 2572 | 166 |
| Lewis | 94.94% | 81.77 | 165 | 1298 | 73 | 17 | 9 | 1 |
| Lincoln | 94.14% | 122.38 | 288 | 1027 | 259 | 2 | 0 | 0 |
| Logan | 94.85% | 77.24 | 180 | 2057 | 2628 | 27 | 116 | 23 |
| McDowell | 95.86% | 74.33 | 152 | 1572 | 138 | 1 | 5 | 0 |
| Marion | 96.19% | 84.47 | 213 | 2829 | 135 | 28 | 37 | 0 |
| Marshall | 98.36% | 24.68 | 68 | 1416 | 53 | 51 | 8 | 0 |
| Mason | 96.97% | 67.06 | 172 | 1494 | 93 | 4 | 18 | 0 |
| Mercer | 96.71% | 76.47 | 230 | 4016 | 154 | 66 | 41 | 5 |
| Mineral | 95.25% | 61.08 | 134 | 1274 | 78 | 7 | 36 | 0 |
| Mingo | 93.77% | 79.97 | 200 | 1082 | 22 | 3 | 7 | 5 |
| Monongalia | 96.8% | 78.68 | 208 | 4257 | 729 | 106 | 451 | 15 |
| Monroe | 96.06% | 83.85 | 196 | 981 | 73 | 0 | 27 | 0 |
| Morgan | 97.23% | 41.13 | 119 | 2635 | 126 | 5 | 71 | 0 |
| Nicholas | 94.7% | 129.34 | 230 | 1838 | 54 | 21 | 1 | 0 |
| Ohio | 98.37% | 12.69 | 49 | 2153 | 983 | 101 | 717 | 3 |
| Pendleton | 98.21% | 29.58 | 51 | 1318 | 28 | 1 | 10 | 2 |
| Pleasants | 96.0% | 26.53 | 59 | 398 | 19 | 15 | 46 | 0 |
| Pocahontas | 97.24% | 56.91 | 122 | 1187 | 2975 | 1 | 80 | 1 |
| Preston | 95.28% | 162.17 | 392 | 2090 | 34 | 4 | 23 | 0 |
| Putnam | 97.08% | 63.21 | 148 | 2323 | 329 | 37 | 305 | 11 |
| Raleigh | 96.92% | 81.72 | 213 | 4524 | 1011 | 51 | 60 | 13 |
| Randolph | 97.09% | 80.98 | 135 | 1988 | 699 | 14 | 20 | 0 |
| Ritchie | 96.1% | 78.51 | 161 | 969 | 21 | 0 | 3 | 2 |
| Roane | 97.12% | 62.61 | 150 | 894 | 88 | 3 | 4 | 0 |
| Summers | 97.51% | 45.09 | 99 | 1518 | 71 | 0 | 12 | 0 |
| Taylor | 95.46% | 52.13 | 114 | 917 | 38 | 2 | 5 | 0 |
| Tucker | 95.78% | 58.09 | 91 | 800 | 82 | 0 | 40 | 0 |
| Tyler | 95.24% | 54.19 | 117 | 691 | 7 | 4 | 0 | 0 |
| Upshur | 96.86% | 73.4 | 154 | 1459 | 115 | 10 | 23 | 20 |
| Wayne | 94.5% | 131.29 | 287 | 1807 | 127 | 29 | 219 | 32 |
| Webster | 95.86% | 62.79 | 117 | 675 | 9 | 0 | 3 | 0 |
| Wetzel | 96.12% | 67.49 | 106 | 973 | 32 | 28 | 2 | 0 |
| Wirt | 95.98% | 48.6 | 100 | 447 | 6 | 0 | 23 | 0 |
| Wood | 97.56% | 69.71 | 186 | 3520 | 1251 | 195 | 341 | 47 |
| Wyoming | 95.93% | 58.84 | 133 | 1163 | 59 | 0 | 9 | 2 |
