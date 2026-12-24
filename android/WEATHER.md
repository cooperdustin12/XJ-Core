# West Virginia weather · Android 0.14.1 (57)

Open Weather with a connection before leaving service. Refresh saves today and four more Eastern calendar dates for all 55 counties. Tap a day to recolor the map by daily high, then tap a county or choose from the alphabetical list. A county represents one bundled reference point. Elevation and local conditions can vary within its boundaries. These forecasts do not include weather alerts.

## Data and privacy

- Opening Weather checks the saved data first. A missing forecast, six hours of age or a new Eastern date triggers an update. The optional Android periodic job uses any connected network, including metered service. Android can defer it. Both statewide requests use only fixed public coordinates.
- Local point asks before sending a selected point, map center or location rounded to 0.02 degrees. Only the most recent local result is retained and it is shown for a matching rounded point. This lookup is manual. The provider sees the request IP address.
- Private, backup-excluded files store the last valid statewide and local forecasts separately. A single worker checks units, dates, reference proximity and completeness before atomic replacement. Offline days drop out as they pass. Check the saved timestamp before relying on a forecast.
- [Weather data by Open-Meteo](https://open-meteo.com/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The app rounds values and translates weather codes. Review [free endpoint terms](https://open-meteo.com/en/terms) before commercial use.

## Verification

WeatherTest uses synthetic data for offline tests. Pass -Dweather.fixture=/path/to/public-batch.json to exercise a real 55-point response in the statewide test. Keep responses and user locations outside Git.

Phone acceptance remains open. Verify a refresh, switch to airplane mode, reopen Weather, compare counties in both panhandles, rotate, and confirm recovery on reconnection. Check the opt-in schedule under Android power management. This feature requires no ESP32 or vehicle connection. Existing hardware hold remains in place.
