#include <cassert>
#include <cstdio>
#include <string>
#include <vector>

#include "../../firmware/main/storage.hpp"
#include "../../firmware/main/logger.hpp"

template<class Media> bool record(Media& m) {
    xj::Storage<Media> session(m);
    if (!session.start()) return false;
    for (auto row : {"seq\n", "1\n", "2\n"}) {
        if (!session.append(row)) {
            assert(!session.append("unexpected"));
            break;
        }
    }
    bool ok = session.stop();
    assert(session.stop() == ok && !session.append("after stop"));
    return ok;
}

struct MemoryCard {
    std::vector<std::string> files;
    std::string events;
    int failAt = 0;
    bool action(char op) {
        events += op;
        return static_cast<int>(events.size()) != failAt;
    }
    bool mount() { return action('m'); }
    bool openNew() {
        if (!action('o')) return false;
        files.emplace_back();
        return true;
    }
    bool write(const std::string& text) {
        if (!action('w')) {
            files.back() += text.substr(0,1);
            return false;
        }
        files.back() += text;
        return true;
    }
    bool flush() { return action('f'); }
    bool sync() { return action('s'); }
    bool close() { return action('c'); }
    bool unmount() { return action('u'); }
};

static void productionRows() {
    for (int fail : {0, 3, 6, 7, 8}) {
        MemoryCard card;
        card.failAt = fail;
        xj::Storage<MemoryCard> storage(card);
        assert(storage.start());
        bool header = xj::header(&storage);
        assert(header == (fail != 3));
        if (header) {
            std::string body = "GPRMC,120000,A,1230.0,S,02315.0,E,,,010126";
            unsigned checksum = 0;
            for (unsigned char c : body) checksum ^= c;
            char tail[8];
            snprintf(tail, sizeof tail, "*%02X\n", checksum);
            xj::Logger logger;
            auto result = xj::skip;
            for (unsigned char c : "$" + body + tail) result = logger.feed(c, &storage);
            assert(result == (fail ? xj::io_error : xj::saved));
            if (!fail) assert(card.files.back() ==
                "utc,latitude_deg,longitude_deg\n2026-01-01T12:00:00Z,-12.5000000,23.2500000\n");
        }
        assert(storage.stop() == (fail == 0));
        assert(card.events.substr(card.events.size()-2) == "cu");
    }
    puts("PASS production CSV header and logger rows through storage");
}

int main() {
    productionRows();
    const std::string normal = "mowfswfswfscu";
    for (int i=1; i<=static_cast<int>(normal.size()); ++i) {
        MemoryCard card;
        card.failAt = i;
        assert(!record(card));
        std::string expected = normal.substr(0,i);
        if (i >= 3 && i < 12) expected += 'c';
        if (i >= 2 && i < 13) expected += 'u';
        assert(card.events == expected);
        auto before = card.files;
        card.events.clear();
        card.failAt = 0;
        assert(record(card));
        assert(card.events == normal && card.files.back() == "seq\n1\n2\n");
        card.files.pop_back();
        assert(card.files == before);
    }
    puts("PASS storage: 13 injected failures, cleanup order and 13 simulated restarts");
}
