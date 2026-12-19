# Android 0.11.9 offline place search

After rebuilding the 0116 atlas, run `python3 tools/verify_places.py` once from android before packaging assets. This migration targets the original snapshot. Recheck source IDs and geometry before using another snapshot. Never run on a user's stored data.

The official [Tudor's directory](https://tudorsbiscuitworld.com/locations/) lists 173 Virginia Ave, Smithers. Retain the point in the named building footprint in d_381_-814.xjmap. The point represents the building, not a surveyed entrance. Flag other distant name and phone matches for review since chains may share a number.

Check nearby Food and Tudor's searches from a simulated Smithers fix after panning away. Search this area selects the current map center. Use my GPS resets the origin. Display direct distances from the search snapshot. Verify the labeled fallback with no location available.

Structural checks and name matching cannot establish real-world completeness or current operating status.
