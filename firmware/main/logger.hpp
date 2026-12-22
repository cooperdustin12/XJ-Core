#pragma once
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <cmath>
#include <cctype>
#include <unistd.h>
namespace xj {
inline bool digits(const char* s,int n){
 for(int i=0;i<n;i++) if(s[i]<'0'||s[i]>'9') return false;
 return true;
}
inline bool decimal(const char* s,int n){
 if(!digits(s,n)) return false;
 s+=n;
 if(!*s) return true;
 if(*s++!='.'||!*s) return false;
 while(*s) if(!isdigit((unsigned char)*s++)) return false;
 return true;
}
inline bool coord(const char* s,const char* h,bool lat,double& out){
 int n=lat?2:3;
 if(!decimal(s,n+2)||strlen(h)!=1||!strchr(lat?"NS":"EW",*h)) return false;
 double minutes=atof(s+n);
 if(minutes>=60) return false;
 int degrees=0;
 for(int i=0;i<n;i++) degrees=degrees*10+s[i]-'0';
 out=degrees+minutes/60;
 if(out>(lat?90:180)) return false;
 if(*h=='S'||*h=='W') out=-out;
 return true;
}
inline bool stamp(const char* d,const char* t,char* out){
 if(strlen(d)!=6||!digits(d,6)||!decimal(t,6)) return false;
 auto two=[](const char* s){return 10*(s[0]-'0')+s[1]-'0';};
 int day=two(d),m=two(d+2),y=2000+two(d+4);
 int days[]={0,31,28+(y%4==0),31,30,31,30,31,31,30,31,30,31};
 if(m<1||m>12||day<1||day>days[m]||two(t)>23||two(t+2)>59||two(t+4)>59) return false;
 snprintf(out,32,"20%.2s-%.2s-%.2sT%.2s:%.2s:%.2sZ",d+4,d+2,d,t,t+2,t+4);
 return true;
}
enum Result {skip,saved,io_error};
inline bool append_row(FILE* file, const char* row) {
 return fputs(row,file)>=0 && !fflush(file) && !fsync(fileno(file));
}
template<class Store> bool append_row(Store* store, const char* row) {
 return store->append(row);
}
struct Logger {
 char last[32]={};
 template<class Sink> Result process(char* line,Sink* f){
  char* star=strchr(line,'*');
  if(*line!='$'||!star||strlen(star)!=3||!isxdigit(star[1])||!isxdigit(star[2])) return skip;
  unsigned sum=0;
  for(char* p=line+1;p<star;p++) sum^=(unsigned char)*p;
  if(sum!=strtoul(star+1,nullptr,16)) return skip;
  *star=0;
  char* a[16]={line}; int count=1;
  for(char* p=line;*p&&count<16;p++) if(*p==','){*p=0;a[count++]=p+1;}
  if(count<10||(strcmp(a[0],"$GPRMC")&&strcmp(a[0],"$GNRMC"))||strcmp(a[2],"A")) return skip;
  if(count>12&&(!strcmp(a[12],"N")||!strcmp(a[12],"S"))) return skip;
  double lat,lon; char utc[32];
  if(!coord(a[3],a[4],true,lat)||!coord(a[5],a[6],false,lon)||!stamp(a[9],a[1],utc)||!strcmp(last,utc)) return skip;
  char row[96];
  int n=snprintf(row,sizeof row,"%s,%.7f,%.7f\n",utc,lat,lon);
  if(n<=0||static_cast<size_t>(n)>=sizeof row||!append_row(f,row)) return io_error;
  strcpy(last,utc);
  return saved;
 }
 char buffer[128]={}; unsigned used=0;
 template<class Sink> Result feed(unsigned char c,Sink* f){
  if(c=='$') used=0;
  if(c=='\r'||c=='\n'){
   buffer[used]=0; used=0;
   return process(buffer,f);
  }
  if(c<32||c>126||used>=sizeof(buffer)-1) used=0;
  else if(used||c=='$') buffer[used++]=c;
  return skip;
 }
};
template<class Sink> bool header(Sink* f){
 return append_row(f,"utc,latitude_deg,longitude_deg\n");
}
}
