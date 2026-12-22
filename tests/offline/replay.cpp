#include "../../bench/main/fixes.hpp"
#include <cassert>
#include <string>
using bench::Fixes;

static std::string frame(std::string body) {
    unsigned sum = 0;
    for (char c : body) sum ^= c;
    char suffix[8];
    snprintf(suffix, sizeof suffix, "*%02X\r\n", sum);
    return "$" + body + suffix;
}

int main() {
    Fixes f;
    unsigned seq = 0;
    auto step = [&](int ms, const std::string &input, Fixes::State expected) {
        for (unsigned char c : input) f.feed(c, ms);
        const auto state = f.status(ms);
        assert(state == expected);
        const char* states[] = {"waiting", "valid", "no-fix", "stale", "invalid"};
        printf("XJ1,gps,%u,%d,%s,", ++seq, ms, states[state]);
        if (state == Fixes::valid) {
            printf("%lld,%s,%lld,%lld\n", static_cast<long long>(ms-f.received),
                   f.last, llround(f.latitude*1e7), llround(f.longitude*1e7));
        } else puts("-,-,-,-");
    };
    auto sample = [](char second) {
        std::string body = "GNRMC,120000,A,1230.0,S,02315.0,E,,,010126";
        body[11] = second;
        return frame(body);
    };
    step(0, "$GPRMC,12", Fixes::waiting);
    step(100, sample('0'), Fixes::valid);
    step(2900, sample('0'), Fixes::valid);
    step(3100, "", Fixes::stale);
    step(3200, frame("GPRMC,120001,V,,,,,,,010126"), Fixes::no_fix);
    auto corrupt = sample('2');
    corrupt[8] = '9';
    step(3300, corrupt, Fixes::invalid);
    step(3400, sample('3'), Fixes::valid);
    step(6400, "$GNRMC,1200", Fixes::stale);
    step(6500, sample('4'), Fixes::valid);
    step(6600, sample('2'), Fixes::valid);
    assert(f.accepted == 3 && f.repeats == 2 && f.errors == 3);
    fprintf(stderr, "PASS GPS replay: 10 transitions, 3 accepted, 2 repeat/old, 3 framing/checksum errors\n");
}
