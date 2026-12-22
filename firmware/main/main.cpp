#include "logger.hpp"
#include "storage.hpp"
#include "driver/uart.h"
#include "driver/sdspi_host.h"
#include "esp_vfs_fat.h"
#include "sdmmc_cmd.h"
#include "esp_log.h"
#include "esp_timer.h"
#include <sys/stat.h>
#include <cerrno>

struct Card {
    sdmmc_host_t host = SDSPI_HOST_DEFAULT();
    sdmmc_card_t* card = nullptr;
    FILE* file = nullptr;
    bool busReady = false;
    spi_host_device_t id() const { return static_cast<spi_host_device_t>(host.slot); }

    bool mount() {
        host.max_freq_khz = 5000;
        spi_bus_config_t bus{};
        bus.mosi_io_num = 11;
        bus.miso_io_num = 13;
        bus.sclk_io_num = 12;
        bus.quadwp_io_num = bus.quadhd_io_num = -1;
        busReady = spi_bus_initialize(id(), &bus, SPI_DMA_CH_AUTO) == ESP_OK;
        if (!busReady) return false;
        sdspi_device_config_t dev = SDSPI_DEVICE_CONFIG_DEFAULT();
        dev.host_id = id();
        dev.gpio_cs = GPIO_NUM_10;
        esp_vfs_fat_sdmmc_mount_config_t cfg{};
        cfg.max_files = 2;
        cfg.format_if_mount_failed = false;
        return esp_vfs_fat_sdspi_mount("/sd", &host, &dev, &cfg, &card) == ESP_OK;
    }
    bool openNew() {
        for (int i = 0; i < 10000; ++i) {
            char path[32];
            snprintf(path, sizeof path, "/sd/XJ%04d.CSV", i);
            struct stat st;
            if (stat(path, &st) == 0) continue;
            if (errno != ENOENT) return false;
            file = fopen(path, "a");
            return file != nullptr;
        }
        return false;
    }
    bool write(const char* row) {
        size_t n = strlen(row);
        return fwrite(row, 1, n, file) == n;
    }
    bool flush() { return fflush(file) == 0; }
    bool sync() { return fsync(fileno(file)) == 0; }
    bool close() { return fclose(file) == 0; }
    bool unmount() { return esp_vfs_fat_sdcard_unmount("/sd", card) == ESP_OK; }
};

static bool run(xj::Storage<Card>& storage, bool& uartOwned) {
    if (!storage.start() || !xj::header(&storage)) return false;
    uart_config_t u{};
    u.baud_rate = 9600;
    u.data_bits = UART_DATA_8_BITS;
    u.parity = UART_PARITY_DISABLE;
    u.stop_bits = UART_STOP_BITS_1;
    u.flow_ctrl = UART_HW_FLOWCTRL_DISABLE;
    u.source_clk = UART_SCLK_DEFAULT;
    if (uart_param_config(UART_NUM_1, &u) != ESP_OK ||
        uart_set_pin(UART_NUM_1, -1, 17, -1, -1) != ESP_OK ||
        uart_driver_install(UART_NUM_1, 2048, 0, 0, nullptr, 0) != ESP_OK) return false;

    uartOwned = true;
    xj::Logger logger;
    unsigned fixes = 0, bytes = 0;
    int64_t mark = esp_timer_get_time();
    for (;;) {
        unsigned char data[128];
        int n = uart_read_bytes(UART_NUM_1, data, sizeof data, pdMS_TO_TICKS(250));
        if (n < 0) return false;
        for (int i = 0; i < n; ++i) {
            ++bytes;
            auto result = logger.feed(data[i], &storage);
            if (result == xj::io_error) return false;
            if (result == xj::saved) ++fixes;
        }
        if (esp_timer_get_time() - mark >= 5000000) {
            ESP_LOGI("XJ", "GPS bytes in last interval %u, total fixes saved %u", bytes, fixes);
            mark = esp_timer_get_time();
            bytes = 0;
        }
    }
}

extern "C" void app_main() {
    Card media;
    xj::Storage<Card> storage(media);
    bool uartOwned = false;
    if (!run(storage, uartOwned)) ESP_LOGE("XJ", "Logging stopped on initialization or I/O failure");
    if (uartOwned && uart_driver_delete(UART_NUM_1) != ESP_OK)
        ESP_LOGE("XJ", "UART release failed");
    if (!storage.stop()) ESP_LOGE("XJ", "Storage operation or cleanup failed");
    if (media.busReady && spi_bus_free(media.id()) != ESP_OK)
        ESP_LOGE("XJ", "SPI release failed");
}
