#include "../bench/main/fixes.hpp"
#include <cassert>
#include <string>
using bench::Fixes;

static std::string sentence(std::string body) {
    unsigned sum = 0;
    for (char c : body) sum ^= c;
    char end[8];
    snprintf(end, sizeof(end), "*%02X\r\n", sum);
    return "$" + body + end;
}

int main() {
    Fixes f;
    auto send = [&](std::string s, int ms) {
        for (auto c : s) f.feed(c, ms);
    };
    const std::string good = "GPRMC,120000,A,3800.0,N,08100.0,W,,,121226";
    send("noise", 0);
    assert(f.bytes == 5 && f.status(0) == Fixes::waiting);
    send(sentence(good), 1);
    assert(f.accepted == 1 && f.status(3000) == Fixes::valid);
    send(sentence(good), 3000);
    assert(f.repeats == 1 && f.status(3001) == Fixes::stale);
    send(sentence("GPRMC,120001,V,,,,,,,121226"), 3010);
    assert(f.status(3010) == Fixes::no_fix);
    auto bad = sentence(good);
    bad[8] = '3';
    send(bad, 3020);
    assert(f.errors == 1 && f.state == Fixes::invalid);
    send(sentence("GPRMC,123"), 3030);
    send("$GPRMC,123\n", 3040);
    send("$" + std::string(200, 'a') + "\r", 3050);
    send(sentence("GPRMC,120002,A,9900.0,N,08100.0,W,,,121226"), 3060);
    assert(f.errors == 5 && f.accepted == 1);
    send("$GPRMC,12", 3070);
    send(sentence("GNRMC,120003,A,3800.0,N,08100.0,W,,,121226"), 3080);
    assert(f.accepted == 2 && f.errors == 6 && f.state == Fixes::valid);
    send(sentence(good), 5000);
    assert(f.repeats == 2 && f.status(6080) == Fixes::stale);
    send(sentence("GNRMC,120004,A,3800.0,N,08100.0,W,,,121226,,,S"), 6100);
    assert(f.state == Fixes::no_fix);
    puts("PASS bench RMC stream and freshness");
}
