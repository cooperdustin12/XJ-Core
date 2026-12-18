"""Finalize the expanded search database before packaging."""
import sqlite3,sys
d=sqlite3.connect(sys.argv[1])
d.executescript("""
create table locator as select rowid as id,y,x from directory;
create index pinpoint on locator(y,x);
insert into browse select 'Pharmacy',rowid,y,x from directory where kind='Pharmacy And Drug Store';
insert into browse select 'Shopping',rowid,y,x from directory where kind in ('Superstore','Retail','Outlet Store','Shopping Center');
insert into browse select 'Groceries',rowid,y,x from directory where kind in ('Superstore','Grocery Store','Warehouse Club');
delete from browse where category='Groceries' and id in (select rowid from directory where kind='Farm');
create table refs as select directory.rowid as id from directory left join info on directory.rowid=info.id where source='USGS' or kind in ('Lake','Reservoir','River','Ridge','Mountain','Peak','Stream','Summit','Waterfall','Island','Wetland','Cliff','Falls','Pond','Dam','Beach','Recreational Trail Or Path','Street','Forest','Valley','Hill','Gate','Lift Gate','Ford');
create unique index reference on refs(id);
""".replace('index reference ','index reference_id '))
assert d.execute('pragma integrity_check').fetchone()[0]=='ok'
d.close()
