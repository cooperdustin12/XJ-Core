#include <cassert>
#include <cstdio>
#include <string>
#include <vector>

// No physical media. Each acquisition has exactly one release attempt.
template<class Media> bool record(Media& m) {
    if (!m.mount()) return false;
    bool ok = m.openNew();
    if (ok) {
        for (auto row : {"seq\n", "1\n", "2\n"}) {
            if (!m.write(row) || !m.flush() || !m.sync()) {
                ok = false;
                break;
            }
        }
        if (!m.close()) ok = false;
    }
    if (!m.unmount()) ok = false;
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

int main() {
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
