#include "esp_heap_caps.h"
#include "esp_psram.h"
#include "esp_log.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"

static bool check_ram() {
    constexpr size_t words = 4096;
    auto *p = static_cast<volatile uint32_t *>(
        heap_caps_malloc(words * sizeof(uint32_t), MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT));
    if (!p) return false;
    bool ok = true;
    for (unsigned pass = 0; pass < 2; ++pass) {
        const uint32_t pattern = pass ? 0x55555555u : 0xaaaaaaaau;
        for (size_t i = 0; i < words; ++i) p[i] = pattern ^ i;
        for (size_t i = 0; i < words; ++i) if (p[i] != (pattern ^ i)) ok = false;
    }
    heap_caps_free(const_cast<uint32_t *>(p));
    return ok;
}

extern "C" void app_main() {
    const size_t size = esp_psram_is_initialized() ? esp_psram_get_size() : 0;
    const bool ok = size == 8 * 1024 * 1024 && check_ram();
    for (unsigned seq = 0;; ++seq) {
        ESP_LOGI("XJ", "heartbeat=%u psram_bytes=%u sample16KiB=%s",
                 seq, unsigned(size), ok ? "PASS" : "FAIL");
        vTaskDelay(pdMS_TO_TICKS(2000));
    }
}
