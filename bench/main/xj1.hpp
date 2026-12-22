#pragma once
#include "fixes.hpp"

namespace bench {
// Caller owns this sensitive buffer. Never log payloads or send them to the console.
inline size_t serialize(const Fixes& fix, unsigned sequence, int64_t now, char (&out)[162]) {
    out[0] = 0;
    if (now < 0 || now < fix.received) return 0;
    const auto status = fix.status(now);
    const char* names[] = {"waiting", "valid", "no-fix", "stale", "invalid"};
    int written;
    if (status == Fixes::valid) {
        written = snprintf(out, sizeof(out), "XJ1,gps,%u,%lld,valid,%lld,%s,%lld,%lld\n",
            sequence, static_cast<long long>(now), static_cast<long long>(now - fix.received),
            fix.last, llround(fix.latitude * 1e7), llround(fix.longitude * 1e7));
    } else {
        written = snprintf(out, sizeof(out), "XJ1,gps,%u,%lld,%s,-,-,-,-\n",
            sequence, static_cast<long long>(now), names[status]);
    }
    if (written <= 0 || static_cast<size_t>(written) >= sizeof(out)) {
        out[0] = 0;
        return 0;
    }
    return static_cast<size_t>(written);
}
}
