# Radio • US offline reference

Open Radio from the main navigation. Scroll the service selector horizontally. Tap the text on a card to see the service note and copy its MHz value. The star toggles a local favorite. The last filter is retained. Search works within the selected filter. Choose All to search across services.

## Indoor checks

- Search CB channel 9 and confirm the use restriction. Compare CB 23, 24 and 25 in channel order.
- Search 462.5500 and inspect both shared services. Under GMRS check that Input 15 is 467.5500 MHz.
- Search 146.52 under HAM. Expect a calling entry and the enclosing band overview. Phone privileges do not extend across every listed band.
- Star an entry, rotate, close and reopen Radio and verify Saved. Clear the star. Repeat without connectivity.
- Check large text on the main navigation and the Radio filter strip. Confirm recording continues when visiting Radio.

## Scope and maintenance

The pipe-separated asset contains service, channel or band, MHz and summary. GMRS labels follow the shared FRS numbering, with paired inputs identified separately. MURS labels use ascending order. NOAA is a separate receive-only reference. Amateur ranges describe the US Region 2 allocation envelope and selected conventions. They do not grant privileges. Offsets, access tones and coverage for individual repeater sites are outside this static directory. No tuner, RF control or weather alert reception is included.

Run python3 checks/radio.py after edits. Before release, review the current regulations including exceptions and equipment requirements.

- [47 CFR Part 95](https://www.ecfr.gov/current/title-47/chapter-I/subchapter-D/part-95) §§95.305, 95.335, 95.563, 95.567, 95.931, 95.963, 95.967, 95.1705, 95.1763, 95.1767, 95.2763 and 95.2767
- [47 CFR Part 97](https://www.ecfr.gov/current/title-47/chapter-I/subchapter-D/part-97) §§97.5, 97.301, 97.303, 97.305, 97.307 and 97.313
- [ARRL voluntary band plan](https://www.arrl.org/band-plan)
- [NWS weather frequencies](https://www.weather.gov/nwr/station_listing)

## 0.7.3 source audit

Two new columns hold a status label and source IDs. Numeric IDs reference Title 47 CFR sections. Radio.kt maps the remaining IDs to the FAA AIM, AirNav, NWS, ARRL and community references. Tap a card for its citations, then Sources to choose an external web page. The catalog remains available offline. The first three columns are unchanged for previous entries so existing stars remain valid.

The CB frequency table does not assign every channel to a dedicated activity. The service rule in §95.931 limits channel 9 to emergencies or traveler assistance and requires emergency priority across all channels. Regional customs are advisory and may differ locally. The app uses shared descriptions where no special purpose was established.

Aviation covers selected US frequencies and three KCRW listings. These are static listening references. For flight operations use current FAA publications. Frequency assignments can vary by geography and station type. See 47 CFR §§87.173, 87.187, 87.217, 87.241, 87.263, 87.303 and 87.323, plus FAA AIM 4-1-9. Check that KCRW and CTAF are searchable, source links open only by choice, and saved items from 0.7.2 still display.
