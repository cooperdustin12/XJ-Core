# First pilot decision sheet
**Question** Can a mechanic use the recorded event to choose the next test for an intermittent hesitation? Start with the owner's Jeep. Test with independent shops before designing a production enclosure.

| Stage | Evidence to keep | Stop or redesign if |
|---|---|---|
| Software | Reopen an exported clip and match values against source | Simulation labels disappear or timestamps change |
| USB bench | Successful ESP build, ten GPS fixes, reboot into a second log with first unchanged | Wrong pins, corrupt records or unstable power |
| Parked Jeep | Exact protocol, supported signals and worst sample gaps over three sessions | Missing relevant signals or sample gaps longer than the symptom |
| Standalone | Capture on a bench without laptop, then recover after interrupted power | EX host interface, USB power path or serial driver remains unproven |
| Vehicle prototype | Review electrical protection, mounting, key-off current and recovery with an automotive engineer | Any interference with vehicle operation or starting reserve |
| Customer trial | Obtain permission, minimize data, agree retention, give technician a time-limited engine clip | Location collection unnecessary or participant cannot remove data |
| Manufacturing | Supplier quotes, design review, assembly test fixture, traceable serials, compliance and liability review, return cost | Unresolved safety issues or no evidence customers will pay |

Do not commit to the EX as a production component. Compare an embedded OBD interface against USB hosting after recording actual protocol and rates. Preserve a physically accessible diagnostic port. Keep the first pilot read-only.

## Shop interview
Ask the same questions at three shops. Start before showing the example.
1. Describe the last intermittent problem you could not reproduce. How much technician time did it cost?
2. What did your current scanner record? Which signals and sample intervals were missing?
3. Show the synthetic clip. What decision could you make with it? What would still require another tool?
4. Would you try a supervised demonstration on a parked vehicle? Who decides whether to pay and what acceptance test would they use?

Record shop alias, symptom, missing evidence, next diagnostic action and concrete pilot commitment. Suggested gate: two shops independently describe the same gap and one agrees to test. This supports a small trial only. No orders, volume production or revenue forecast yet.

## Unit economics
For each quote record quantity, lead time, landed components, assembly and test, scrap, packaging, shipping, support, payment fees, cloud costs and warranty reserve. Subtract all per-unit costs from actual selling price. Divide fixed development and qualification costs by positive per-unit contribution for break-even units. Replace earlier estimates with real quotes before committing funds.
