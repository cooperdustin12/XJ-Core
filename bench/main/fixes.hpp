#pragma once
#include "../../firmware/main/logger.hpp"
#include <cstdint>

namespace bench {
struct Fixes {
    enum State { waiting, valid, no_fix, stale, invalid };
    unsigned bytes = 0, errors = 0, repeats = 0, accepted = 0;
    char line[128]{}, last[32]{};
    size_t used = 0;
    int64_t received = 0;
    // Last accepted sample. Consumers must gate access on status(ms).
    double latitude = 0, longitude = 0;
    State state = waiting;

    State status(int64_t ms) const {
        return state == valid && ms - received >= 3000 ? stale : state;
    }
    void reject() { ++errors; state = invalid; used = 0; }
    void parse(int64_t ms) {
        line[used] = 0;
        used = 0;
        char *star = strchr(line, '*');
        if (!star || strlen(star) != 3 || !isxdigit(star[1]) || !isxdigit(star[2]))
            return reject();
        unsigned sum = 0;
        for (char *p = line + 1; p < star; ++p) sum ^= *p;
        if (sum != strtoul(star + 1, nullptr, 16)) return reject();
        *star = 0;
        if (strncmp(line, "$GPRMC,", 7) && strncmp(line, "$GNRMC,", 7)) return;
        char *a[16] = {line};
        unsigned count = 1;
        for (char *p = line; *p; ++p) {
            if (*p != ',') continue;
            if (count == 16) return reject();
            *p = 0;
            a[count++] = p + 1;
        }
        if (count < 10) return reject();
        if (!strcmp(a[2], "V") || (count > 12 && (!strcmp(a[12], "N") || !strcmp(a[12], "S")))) {
            state = no_fix;
            return;
        }
        double lat, lon;
        char utc[32];
        if (strcmp(a[2], "A") || !xj::coord(a[3], a[4], true, lat) ||
            !xj::coord(a[5], a[6], false, lon) || !xj::stamp(a[9], a[1], utc))
            return reject();
        if (strcmp(utc, last) <= 0) { ++repeats; return; }
        strcpy(last, utc);
        latitude = lat;
        longitude = lon;
        received = ms;
        ++accepted;
        state = valid;
    }
    void feed(unsigned char c, int64_t ms) {
        ++bytes;
        if (c == '$') {
            if (used) reject();
            line[used++] = '$';
        } else if (used) {
            if (c == '\r' || c == '\n') parse(ms);
            else if (c < 32 || c > 126 || used >= sizeof(line) - 1) reject();
            else line[used++] = c;
        }
    }
};
}
