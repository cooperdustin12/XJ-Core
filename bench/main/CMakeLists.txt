set(source heartbeat.cpp)
if(XJ_GPS)
    set(source gps.cpp)
endif()
# Keep dependencies stable during IDF's early component discovery.
idf_component_register(SRCS "${source}" REQUIRES esp_driver_uart esp_timer esp_psram)
