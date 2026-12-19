# XJ Drive Preview 0.11.8 • Android build 47

Explore and the shared destination picker now offer a horizontally scrollable suggestion strip. Tap a proposed label to complete the query and inspect actual matches, including their locality and direct distance when available. Starred and recent suggestions point at a particular saved place. Nearby shortcuts use the existing location reference. In Drive select a start pin or obtain GPS for proximity ranking.

Names are ranked by town or outdoor feature type, repeated names in the catalog and label length. Exact full text search remains available. Single-edit spelling alternatives cover common labels and categories only, after five characters and when prefix matches are exhausted. No query is sent to a server. Clearing recent locations does not remove saved pins. Ambiguous names must be checked against the full result before travel.

After rebuilding the 0.11.6 atlas, run `python3 tools/completions.py` from android before packaging. This generates assets/wv/completions.txt locally, alongside the other untracked geographic data. Missing data leaves history and category hints available. The autocomplete list contains labels only and does not create new routing points.

For field testing in airplane mode try “walm”, “walmart charl”, “summ”, “summersvile” and “gas st”. Change an unfinished search quickly and verify old completions disappear. Compare the names returned in Drive and Explore. Check keyboard clearance in portrait and landscape.
