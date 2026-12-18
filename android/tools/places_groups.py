from places_remote import *
import pyarrow.parquet as pq
def process(i):
 p=pq.ParquetFile('p'+str(i))
 groups=[]
 for j in range(p.num_row_groups):
  g=p.metadata.row_group(j)
  if g.column(49).statistics.min<=-77.6 and g.column(51).statistics.max>=-82.7 and g.column(50).statistics.min<=40.7 and g.column(52).statistics.max>=37:groups.append(j)
 print(i,len(groups),groups[:6],flush=True)
 if not groups or len(groups)>70:return
 for j in groups:
  g=p.metadata.row_group(j)
  def offset(c):return c.dictionary_page_offset or c.data_page_offset
  a=offset(g.column(0));c=g.column(g.num_columns-1)
  get(i,a,offset(c)+c.total_compressed_size-1)
  table=p.read_row_group(j)
  import pyarrow.compute as pc
  x=pc.struct_field(table['bbox'],'xmin');y=pc.struct_field(table['bbox'],'ymin')
  table=table.filter(pc.and_(pc.and_(pc.less(x,-77.6),pc.greater(x,-82.7)),pc.and_(pc.less(y,40.7),pc.greater(y,37))))
  if len(table):pq.write_table(table,f'w{i}_{j}.parquet')
with cf.ThreadPoolExecutor(6) as pool:list(pool.map(process,range(16)))
