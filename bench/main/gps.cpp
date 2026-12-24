#include "xj1.hpp"
#include "driver/uart.h"
#include "esp_timer.h"
#include "esp_log.h"
#include "freertos/FreeRTOS.h"

extern "C" void app_main() {
    constexpr auto port = UART_NUM_1;
    uart_config_t cfg{};
    cfg.baud_rate = 9600;
    cfg.data_bits = UART_DATA_8_BITS;
    cfg.parity = UART_PARITY_DISABLE;
    cfg.stop_bits = UART_STOP_BITS_1;
    cfg.flow_ctrl = UART_HW_FLOWCTRL_DISABLE;
    cfg.source_clk = UART_SCLK_DEFAULT;
    ESP_ERROR_CHECK(uart_param_config(port, &cfg));
    ESP_ERROR_CHECK(uart_set_pin(port, UART_PIN_NO_CHANGE, 17, UART_PIN_NO_CHANGE, UART_PIN_NO_CHANGE));
    ESP_ERROR_CHECK(uart_driver_install(port, 2048, 0, 0, nullptr, 0));
    bench::Fixes fixes;
    const char *names[] = {"waiting", "valid", "no-fix", "stale", "invalid"};
    int64_t next = 0;
    unsigned sequence = 0;
    for (;;) {
        uint8_t data[128];
        int n = uart_read_bytes(port, data, sizeof(data), pdMS_TO_TICKS(100));
        const auto now = esp_timer_get_time() / 1000;
        if (n < 0) { ESP_LOGE("GPS", "UART failure, fix unavailable"); return; }
        for (int i = 0; i < n; ++i) fixes.feed(data[i], now);
        if (now >= next) {
            char payload[162];
            if (!bench::serialize(fixes, ++sequence, now, payload)) {
                ESP_LOGE("GPS", "Frame rejected");
            }
            // No transport attached during bench validation.
            ESP_LOGI("GPS", "bytes=%u accepted=%u repeat_or_old=%u errors=%u status=%s",
                     fixes.bytes, fixes.accepted, fixes.repeats, fixes.errors, names[fixes.status(now)]);
            next = now + 1000;
        }
    }
}
