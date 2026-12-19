# Android 0.11.10 search validation

Reuse the 0.11.9 directory and cache. This release changes candidate selection and ranking. It leaves the offline data files intact. Exact and extended store names can compete on distance. Explicit category and map area searches retain their existing origins. Reported distances are direct estimates.

Run PinButtonsTest with the packaged assets. The store checks use public points as synthetic search origins, including five longitude-spaced rows for each of 15 brands and both names for 138 DQ-related records. Multiple source records can describe one store. Also test a late-indexed Main Street result, apostrophes, Montgomery, and manual panning before GPS acquisition.

From android run python3 checks/title_recall.py for FTS title tokens and python3 checks/places_statewide.py with the path to the Census cb_2024_us_county_500k.zip file for geographic checks. The latter requires NumPy and Matplotlib. A generalized county boundary is unsuitable for deciding access or removing border records.

Tests measure retrieval and consistency. They cannot measure phone sensor accuracy or validate every storefront, opening status, or road entrance.
