# World Music · 0.9.0 preview

Music opens a dedicated live internet player from Home. Radio still opens the offline frequency guide. The separate preview package shares the signing identity of the 0.8.0 preview. Existing 0.7.4 users keep their original application.

The station catalog is bundled. It contains public HTTPS stream links with MP3 or AAC metadata from [Radio Browser](https://www.radio-browser.info/). Its metadata is public domain. Broadcasters retain their audio rights. No recordings or subscription credentials are bundled. Listings include nonmusic formats, advertisements, duplicate broadcasters on different streams, and possible geographic restrictions. This is a snapshot. Browsing and starring are local. Playing connects to the streaming provider and its redirects, exposing the listener IP address. There is no GPS requirement, automatic playback, tracking callback or paid account. Location data is not appended to audio requests.

Choose World, Stars or Recent. Search names, language tags, country names or genres. Country and genre selectors combine with text and the low data filter. Results are paged in groups of 80. Mix chooses from the displayed page. The active queue is the page where playback began. Previous and Next wrap within it. Hold a row for details. A star is saved by URL. The last 40 started streams are kept locally. Info clears recent history.

The service uses Android MediaPlayer, audio focus, a foreground media notification and a MediaSession. Returning to the map leaves playback running. Stop ends the stream. Starting again joins the live feed. A timeout or playback error triggers one reconnect attempt. Ongoing loss of service stops audio. Actual startup delay, buffering, data use and supported formats vary. A station with an unknown rate is excluded by Low data. A reported 64 kbps corresponds to roughly 29 MB/hour before overhead.

## Rebuild and test

Run python3 tools/music.py in android before building. Pass an optional downloaded Radio Browser JSON snapshot as its first argument for repeatability. Run python3 checks/music.py to audit integrity, distinct HTTPS URLs, sample search filters and paging. The generated database is ignored in Git. The featured list contains links where an audio sample was decoded during development. Reconfirm availability for future releases.

On Android test playing a station, turning the screen off, returning to the map, switching streams, unplugging headphones, stopping playback, receiving a call and losing connectivity. Confirm no playback on relaunch. In airplane mode check station search, favorites, the offline radio guide and WV map. Verify playback separately on a phone before release.
