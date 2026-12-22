#pragma once
namespace xj {
// One session per mount. The owner stops UART input before releasing the file.
template<class Media> class Storage {
    Media& media;
    bool mounted = false, opened = false, stopped = false, failed = false;
public:
    explicit Storage(Media& m) : media(m) {}
    Storage(const Storage&) = delete;
    Storage& operator=(const Storage&) = delete;
    ~Storage() { stop(); }

    bool start() {
        if (mounted || stopped) return false;
        mounted = media.mount();
        if (mounted) opened = media.openNew();
        failed = !opened;
        if (failed) stop();
        return opened;
    }

    bool append(const char* row) {
        if (!opened || failed || stopped) return false;
        if (!media.write(row) || !media.flush() || !media.sync()) failed = true;
        return !failed;
    }

    bool stop() {
        if (stopped) return !failed;
        stopped = true;
        if (opened && !media.close()) failed = true;
        if (mounted && !media.unmount()) failed = true;
        return !failed;
    }
};
}
