#include "../firmware/main/logger.hpp"
#include <cassert>
#include <string>
#include <iostream>
#include <fstream>
using namespace xj;
std::string msg(std::string body){
 unsigned char c=0; for(char b:body)c^=b;
 char tail[10]; snprintf(tail,sizeof tail,"*%02X\r\n",unsigned(c));
 return "$"+body+tail;
}
int main(int argc,char** argv){
 assert(argc==2);
 FILE* f=fopen(argv[1],"wx");assert(f&&header(f));
 Logger l;
 auto send=[&](std::string s){
  Result r=skip;
  for(char c:s){auto a=l.feed(c,f); if(a!=skip)r=a;}
  return r;
 };
 std::string a="GPRMC,120000.00,A,3820.000,N,08136.000,W,0,0,121226,,,A";
 auto broken=msg(a);broken[9]='9';
 assert(send(broken)==skip);
 for(auto test:{"GPRMC,120001,V,3820.000,N,08136.000,W,,,121226",
 "GPRMC,120001,A,3860.000,N,08136.000,W,,,121226",
 "GPRMC,120001,A,3820.000,N,18136.000,W,,,121226",
 "GPRMC,120001,A,3820.000,N,08136.000,W,,,310226",
 "GPRMC,120001,A,,N,08136.000,W,,,121226",
 "GPGGA,120001,A,3820.000,N,08136.000,W,,,121226"})
  assert(send(msg(test))==skip);
 assert(send("$"+std::string(200,'x')+msg(a))==saved);
 assert(send(msg(a))==skip);
 assert(send(msg("GNRMC,120001,A,3300.00,S,15100.00,E,,,121226,,,A"))==saved);
 fclose(f);
 std::ifstream file(argv[1]); std::string s;
 getline(file,s);assert(s=="utc,latitude_deg,longitude_deg");
 getline(file,s);assert(s=="2026-12-12T12:00:00Z,38.3333333,-81.6000000");
 getline(file,s);assert(s=="2026-12-12T12:00:01Z,-33.0000000,151.0000000");
 assert(!getline(file,s));
 f=fopen("/dev/full","w");assert(f&&send(msg(a))==io_error);fclose(f);
 std::cout<<"PASS GPS parser, CSV and failed-write checks. Synthetic data only.\n";
}
