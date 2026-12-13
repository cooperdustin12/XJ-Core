#include "logger.hpp"
#include "driver/uart.h"
#include "driver/sdspi_host.h"
#include "esp_vfs_fat.h"
#include "sdmmc_cmd.h"
#include "esp_log.h"
#include "esp_timer.h"
#include <sys/stat.h>
#include <cerrno>
extern "C" void app_main(){
 sdmmc_host_t host=SDSPI_HOST_DEFAULT();
 host.max_freq_khz=5000;
 spi_bus_config_t bus={};
 bus.mosi_io_num=11; bus.miso_io_num=13; bus.sclk_io_num=12;
 bus.quadwp_io_num=-1; bus.quadhd_io_num=-1;
 auto id=static_cast<spi_host_device_t>(host.slot);
 ESP_ERROR_CHECK(spi_bus_initialize(id,&bus,SPI_DMA_CH_AUTO));
 sdspi_device_config_t dev=SDSPI_DEVICE_CONFIG_DEFAULT();
 dev.host_id=id; dev.gpio_cs=GPIO_NUM_10;
 esp_vfs_fat_sdmmc_mount_config_t cfg={};
 cfg.max_files=2; cfg.format_if_mount_failed=false;
 sdmmc_card_t* card=nullptr;
 if(esp_vfs_fat_sdspi_mount("/sd",&host,&dev,&cfg,&card)!=ESP_OK){
  ESP_LOGE("XJ","Card mount failed. No formatting attempted.");return;
 }
 char path[32]; FILE* f=nullptr;
 for(int i=0;i<10000;i++){
  snprintf(path,sizeof path,"/sd/XJ%04d.CSV",i);
  struct stat st;
  if(stat(path,&st)==0) continue;
  if(errno==ENOENT) f=fopen(path,"a");
  break;
 }
 if(!f||!xj::header(f)){ESP_LOGE("XJ","Cannot create log");return;}
 ESP_LOGI("XJ","Recording to %s",path);
 uart_config_t u={};
 u.baud_rate=9600; u.data_bits=UART_DATA_8_BITS; u.parity=UART_PARITY_DISABLE;
 u.stop_bits=UART_STOP_BITS_1; u.flow_ctrl=UART_HW_FLOWCTRL_DISABLE; u.source_clk=UART_SCLK_DEFAULT;
 ESP_ERROR_CHECK(uart_param_config(UART_NUM_1,&u));
 ESP_ERROR_CHECK(uart_set_pin(UART_NUM_1,-1,17,-1,-1));
 ESP_ERROR_CHECK(uart_driver_install(UART_NUM_1,2048,0,0,nullptr,0));
 xj::Logger logger; unsigned fixes=0,bytes=0; int64_t mark=esp_timer_get_time();
 while(true){
  unsigned char data[128];
  int n=uart_read_bytes(UART_NUM_1,data,sizeof data,pdMS_TO_TICKS(250));
  for(int i=0;i<n;i++){
   bytes++;
   auto result=logger.feed(data[i],f);
   if(result==xj::io_error){ESP_LOGE("XJ","Write failed. Logging stopped");fclose(f);return;}
   if(result==xj::saved) fixes++;
  }
  if(esp_timer_get_time()-mark>=5000000){
   ESP_LOGI("XJ","GPS bytes in last interval %u, total fixes saved %u",bytes,fixes);
   mark=esp_timer_get_time();bytes=0;
  }
 }
}
