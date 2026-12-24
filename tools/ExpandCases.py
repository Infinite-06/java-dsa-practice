"""Rebuild test data from the public v1.5.2 fixtures and independent oracles."""
from pathlib import Path
from random import Random
from math import comb, factorial, prod
from string import ascii_uppercase as ABC
import io, subprocess, zipfile
import os
os.chdir(Path(__file__).resolve().parent.parent)
# The public baseline is pinned so this also works without a tag checkout.
seed="56528bb72706f8fc52aa01451f0b738763fa3ec4"
archive=subprocess.check_output(["git","archive","--format=zip",seed,"assets"])
old=zipfile.Path(zipfile.ZipFile(io.BytesIO(archive)),"assets/")
def lines(p):return p.read_text(encoding='utf-8-sig').splitlines()
def seq(x):return ' '.join(map(str,x))
def bracket(x):return '['+', '.join(map(str,x))+']'
def truth(x):return str(x).lower()
def number(s):return int(s[1:3])
lo,hi=-2147483648,2147483647
def down(a,i,n):
 while i*2+1<n:
  j=i*2+1
  if j+1<n and a[j+1]>a[j]:j+=1
  if a[i]>=a[j]:return
  a[i],a[j]=a[j],a[i];i=j
def makeheap(a):
 for i in reversed(range(len(a)//2)):down(a,i,len(a))
 return a
def build(values):
 if not values:return None
 x=values[0]
 return [x,build([k for k in values[1:] if k<x]),build([k for k in values[1:] if k>=x])]
def insert_left(values):
 if not values:return None
 x=values[0]
 return [x,insert_left([v for v in values[1:] if v<=x]),insert_left([v for v in values[1:] if v>x])]
def enc(t):
 if t is None:return '#'
 return seq([t[0],enc(t[1]),enc(t[2])])
def walk(t,order):
 if not t:return ''
 return ''.join((t[0] if i==0 else walk(t[i],order)) for i in order)
def delete(t,x):
 if x!=t[0]:
  i=1+(x>t[0]);t[i]=delete(t[i],x);return t
 if not t[1] or not t[2]:return t[1] or t[2]
 p=t[2]
 while p[1]:p=p[1]
 t[0]=p[0];t[2]=delete(t[2],p[0]);return t
def hanoi(n,a='a',b='b',c='c'):
 if n:
  yield from hanoi(n-1,a,c,b)
  yield f'move {n} from {a} to {c}'
  yield from hanoi(n-1,b,a,c)
def best(a):
 # exhaustive segment sums, tie order follows the course's recursive split
 def ranges(i,j):
  if i==j:yield i,j;return
  m=(i+j)//2
  yield from ranges(i,m);yield from ranges(m+1,j)
  for l in range(m,i-1,-1):
   for r in range(m+1,j+1):yield l,r
 return max(([i,j,sum(a[i:j+1])] for i,j in ranges(0,len(a)-1)),key=lambda t:t[2])
def graph(k,j,r):
 n=3+j%12;v=ABC[:n];s=v[j%n]
 edges=[(a,b) for a in v for b in v if a!=b]
 r.shuffle(edges)
 edges=edges[:[n//2,n-1,2*n,n*3,n*n][j%5]]
 if j%7==0:edges=list(zip(v,v[1:]))+[(v[-1],v[0])];s='A'
 if j%11==0:edges=[('A',b) for b in reversed(v[1:])];s='A'
 if k=='P47':
  rank=r.sample(v,n)
  edges=[(a,b) for a,b in edges if rank.index(a)<rank.index(b)]
 if k in ('P48','P49','P50'):
  if k!='P50':
   order=r.sample(v,n)
   edges=list(dict.fromkeys(tuple(sorted(e)) for e in list(zip(order,order[1:]))+edges))
  ee=[(a,b, (j%4 if j%9==0 else r.choice([0,99,r.randrange(100)]) if j%3==0 else r.randrange(100))) for a,b in edges]
  line=seq([n]+[a+b+str(w) for a,b,w in ee])
  if k=='P50':
   # Bellman-Ford from A
   dist=dict.fromkeys(v,hi);dist['A']=0
   for _ in range(n-1):
    for a,b,w in ee:dist[b]=min(dist[b],dist[a]+w)
   return line,bracket(dist.values())
  # minimum spanning cut
  seen={'A'};total=0
  while len(seen)<n:
   w,a,b=min((w,a,b) for a,b,w in ee if (a in seen)!=(b in seen))
   total+=w;seen.update([a,b])
  return line,total
 adj={a:[b for u,b in edges if a==u] for a in v}
 line=seq([n]+([] if k=='P46-C' else ['-' if k=='P47' else s])+[a+b for a,b in edges])
 if k=='P45':
  order=[s];d={s:0};par={s:'-'}
  for a in order:
   for b in adj[a]:
    if b not in d:order.append(b);d[b]=d[a]+1;par[b]=a
  return line,seq(order)+' / '+seq(f'{a}:{d[a]}:{par[a]}' for a in v if a in d)
 if k=='P46-A':
  order=[];stack=[s]
  while stack:
   a=stack.pop()
   if a not in order:order.append(a);stack.extend(adj[a])
  return line,seq(order)
 time=0;start={};end={};par={}
 def visit(a,p):
  nonlocal time
  time+=1;start[a]=time;par[a]=p
  for b in adj[a]:
   if b not in start:visit(b,a)
  time+=1;end[a]=time
 for a in (s if k=='P46-B' else v):
  if a not in start:visit(a,'-')
 if k=='P47':return line,bracket(reversed(end))
 return line,seq(f'{a}:{start[a]}:{end[a]}:{par[a]}' for a in v if a in start)
def gen(k,j,r):
 p=number(k);ri=r.randint;pick=r.choice
 n=[2,3,4,5,6,7,8,9,15,16,17,31,32,33,63,64,65][j%17]
 a=[ri(-8,8) for _ in range(n)]
 if j%8==0:a=sorted(a)
 if j%8==1:a=sorted(a,reverse=True)
 if j%8==2:a=[ri(-9,9)]*n
 if j%8==3:a=[pick([hi,0,lo,1,-1]) for _ in a]
 if j%8==4:a=[ri(-9999,9999) for _ in a]
 if p==2:
  a=[pick(['a','AA','A','aa','z','X','Z','a1','10','2','0','xyz','ab','aba']) if j%2 else ''.join(r.choices('AbBcCdD012',k=ri(1,6))) for _ in a]
 if p in (7,8,9):
  cap=10000 if p==7 else hi
  a=[ri(0,cap) if j%2 else pick([0,1,9,10,11,99,100,255,256,257,9999,10000,cap]) for _ in a]
  if p>7 and j%4==3:a=[pick([2**ri(1,30),10**ri(1,9)])+ri(-1,1) for _ in a]
 if p==4 and j%3:
  l=ri(0,n-2);h=ri(l+1,n-1);m=ri(l,h-1)
  cmd=f'sort {l} {h}'
  if j%3==1:
   a[l:m+1]=sorted(a[l:m+1],reverse=True);a[m+1:h+1]=sorted(a[m+1:h+1],reverse=True)
   cmd=f'merge {l} {m} {h}'
  s=cmd+' | '+seq(a);a[l:h+1]=sorted(a[l:h+1],reverse=True)
  return s,a
 if p<=9:return seq(a),bracket(sorted(a,reverse=p in (3,4)))
 if p in (10,11,12,32,38):
  if p==38:a=sorted(r.sample(range(-150,151),n))
  x=[a[0],a[-1],a[n//2],10001,lo,hi,pick(a)][j%7]
  s=seq([x]+a)
  if p==11:
   a.reverse();before=str(a)
   if x in a:a.remove(x)
   return s,before+' -> '+str(a)
  if p==32:return s,truth(x in a)
  return s,a.index(x) if x in a else {10:'nil',12:'null',38:-1}[p]
 if p in (13,15,17):
  cap=1+j%7
  ops=[('-' if r.random()<0.45 else str(ri(-50,50) if p==17 else ri(-80,80)/4)) for _ in range(10+n)]
  if j%3==0:ops=[str(x) for x in range(cap)]+['-',str(-j)]*cap+ops+['-']*(cap+1)
  vals=[];ans=[]
  for x in ops:
   if x=='-':ans.append(vals.pop(-1 if p==13 else 0) if vals else 'Underflow')
   elif p!=17 and len(vals)==cap:ans.append('Overflow')
   else:vals.append(int(x) if p==17 else float(x))
  if p==13:ans.append(truth(not vals))
  return seq(([] if p==17 else [cap])+ops),bracket(ans)
 if p in (14,16):return seq(a),bracket((a[::-1] if p==14 else a)+['Underflow'])
 if p==18:
  if j%3==0:return seq(a),makeheap(a.copy())
  h=ri(2,n);i=0 if j%4==1 else ri(0,h//2-1)
  a[:h]=makeheap(a[:h]);a[i]=lo if j%4 else ri(-10,10)
  if j%2:a.extend([hi,hi])
  s=f'{i+int(k.endswith("A"))} {h} | '+seq(a)
  down(a,i,h);return s,a
 if p==19:
  m=pick([1,2,n,n+1,n//2]);return seq([m]+a),sorted(a)[:m]
 if p in (20,21):
  v=r.sample(ABC,ri(2,26));t=build(sorted(v,reverse=j%2==1) if j%6<2 else v)
  pre,ino,post=(walk(t,o) for o in [(0,1,2),(1,0,2),(1,2,0)])
  return pre+';'+ino,seq(post) if p==20 else ' / '.join(map(seq,[pre,ino,post]))
 if p==22:return seq(a),enc(build(a))
 if 23<=p<=26:
  a=r.sample(range(-100,101),n)
  if j%6 in (0,1):a.sort(reverse=j%6==0)
  x=[a[0],min(a),max(a),a[-1],pick(a),a[0]][j%6]
  if p==23 and j%4==2:x=101
  s=seq([x]+a);t=build(a)
  if p==26:return s,enc(delete(t,x))
  if p==23:
   parent='#'
   while t and t[0]!=x:parent=t[0];t=t[1+(x>t[0])]
   return s,seq([x,parent]) if t else '#'
  a.sort();i=a.index(x)+(1 if p==24 else -1)
  return s,a[i] if 0<=i<n else '#'
 if p==27:
  t=build(a)
  if j%2:
   if t[1]:t[0]=t[1][0]=0;t[1][0]=1
   else:t[0]=0;t[2][0]=-1
  return enc(t),truth(j%2==0)
 if p==28:
  a=[ri(-400,400)/8 for _ in a];m=ri(1,n)
  if m<n:a[-1]=-999.0
  return seq([m]+a),min(a[:m])
 if p==30:
  s=str(ri(1,999999999)) if j%2 else ''.join(r.choices('2468' if j%4==0 else '13579',k=ri(2,9)))
  return s,prod(int(c) for c in s if int(c)%2)
 if p==31:
  a=[ri(-80,80)/4 for _ in a]
  if n in (32,64):a.pop();n-=1
  if sum(a)==0:a[0]+=1
  return seq(a),format(sum(a)/n,'.6f')
 if p in (33,34):
  s=''.join(r.choices('abAB123',k=n))
  if j%3==0:s=s+s[::-1]
  if j%3==1:s=s+'#'+s[::-1]
  if j%5==0:s=s+'#@'+s[::-1]
  return s,truth(s==s[::-1]) if p==33 else s[::-1]
 if p==36:
  s=str(ri(1,9999));x=[int(s+s[::-1]),int(s+'0'+s[::-1]),ri(lo,hi),ri(1,hi//10)*10,-int(s+s[::-1]),ri(1,hi)][j%6]
  return x,truth(str(x)==str(x)[::-1])
 if p==37:return seq(sorted(a)),str(len(set(a)))+' '+str(sorted(set(a)))
 if p==41:
  m=1+j%6;n=1+j//6%7
  cells=[[ri(-30,30) for _ in range(n)] for _ in range(m)]
  def path(i,h,total,worst):
   total+=cells[i][h];worst=min(worst,total)
   if i==m-1 and h==n-1:return 1-worst
   return min(path(x,y,total,worst) for x,y in [(i+1,h),(i,h+1)] if x<m and y<n)
  return ';'.join(map(seq,cells)),path(0,0,0,0)
 if p==42:
  a=[ri(-10,10) for _ in a]
  if j%4==0:a=[-abs(x)-1 for x in a]
  if j%4==1:a=[pick([0,1,-1]) for _ in a]
  if j%4==2:a=[ri(-8,0) for _ in a];a[n//2-1:n//2+1]=[20,30]
  t=best(a);return seq(a),t if k.endswith('A') else t[2]
 if p==43:
  n=ri(1,30)
  a=[ri(1,100) if j%2 else (x+1)*ri(1,7) for x in range(n)]
  # unbounded knapsack
  val=[0]*(n+1)
  for length,price in enumerate(a,1):
   for i in range(length,n+1):val[i]=max(val[i],val[i-length]+price)
  return seq(a),val[n]
 return graph(k,j,r)
def tree_map_cases():
 # Compute each minimum from the edge list independently of the Java insertion order.
 samples=['DBAC AC7 AB3 AC2 BA6','A','Z ZZ1','CAB','DACB AB0','CBA AB0 BA8',
          'ABC AB2 AB9 AB7','BA BA9 BA1 BA7','XZ ZX10 ZX10 XZ0','XYZ YY0 YY99 ZZ5',
          'DBCA AD99 AC9 AB8 DA0 BA5','WUM MU9 WU9','BYC BC0 CB0 CC0','ZYX YZ8 YX7 XY4 ZX3']
 rng=Random(16251)
 while len(samples)<64:
  names=''.join(rng.sample(ABC,2+len(samples)%11))
  active=names[:len(names)-int(len(samples)%3==0)]
  edges=[rng.choice(active)+rng.choice(active)+str(rng.randrange(100)) for _ in range(rng.randrange(1,32))]
  edges.extend([edges[0][:2]+str(rng.randrange(100)),edges[-1]])
  rng.shuffle(edges)
  line=' '.join([names]+edges)
  if line not in samples:samples.append(line)
 result={}
 for line in samples:
  names,*edges=line.split()
  rows=[]
  for u in sorted(names):
   cols=[]
   for v in sorted(names):
    weights=[int(e[2:]) for e in edges if e[:2]==u+v]
    if weights:cols.append(v+'='+str(min(weights)))
   rows.append(u+'={'+', '.join(cols)+'}')
  result[line]='{'+', '.join(rows)+'}'
 return result

total=0
for row in lines(Path('assets/programs.tsv')):
 f=row.split('\t');k=f[-1];p=number(k);dest=Path('assets',f[0]);src=old/{10:'P02',15:'P25',18:'P08',27:'P36'}.get(p,f[0])
 data=tree_map_cases() if k=="P44" else dict(zip(lines(src/'input.dat'),lines(src/'expected.dat'),strict=True))
 if p==19:
  data={s:str(sorted(list(map(int,s.split()))[1:])[:int(s.split()[0])]) for s in data}
  for s in ["3 9 4 7 9 12 8 8 4 4", "2 3 1 3 3 3", "1 0 -2147483648 2147483647", "4 9 8 7 6 5 4 3 2 1","3 2147483647 0 -1 -2147483648 -2147483648 0"]:
   a=list(map(int,s.split()));data[s]=str(sorted(a[1:])[:a[0]])
 # Start with an ordinary case that illustrates the operation.
 sample={'P34':'Java17','P37':'-8 -2 -2 0 3','P42-A':'-2 1 -3 4 -1 2 1 -5 4','P42-B':'-2 3 -2 0 -8'}.get(k)
 if sample:data={sample:data[sample],**data}
 if p==29:data.update({str(i):str(factorial(i)) for i in range(13)})
 elif p==35:data.update({str(i):' / '.join(hanoi(i)) for i in range(10)})
 elif p==39:data.update({str(i):str(sum(comb(i-a,a) for a in range(i//2+1))) for i in range(45)})
 elif p==40:data.update({seq([x,y]):str(comb(x+y-2,x-1)) for x in range(1,16) for y in range(1,16)})
 else:
  r=Random(15300+p)
  if p==18:
   for offset,h,a in [(0,1,[4,10]),(1,3,[9,1,7,99]),(0,3,[1,8,8]),(1,5,[9,1,6,5,5,88]),(0,6,[0,8,9,7,5,6,99])]:
    line=f'{offset+int(k.endswith("A"))} {h} | '+seq(a);down(a,offset,h);data[line]=str(a)
  j=0
  while len(data)<64:
   s,value=map(str,gen(k,j,r));j+=1
   if s in data:assert data[s]==value,(k,s,value,data[s])
   data[s]=value
   assert j<500,k
 if p==8:
  # Stable key sorting independently checks the single-digit passes.
  digits=[(0,[]),(9,[2147483647])]
  for i in range(10):
   base=10**i
   digits.extend([(i,[2*base+7,base+5,2*base+1,base+1,0,hi,base-1,base,2*base]),
                  (i,[53,13,82,41,22,11,21,32,17,7,7,10,0]),
                  (i,[hi,0,1000000000,2000000000,100,10,0,999999999]+[r.randrange(hi+1) for _ in range(18)])])
  for i,values in digits:
   data[f'digit {i} | '+(seq(values) or '_')]=str(sorted(values,key=lambda x:x//(10**i)%10))
  for i in range(1,11):
   for x in (0,hi,1023456789,10**(i-1)):
    data[f'get {x} {i-1}']=str(x//10**(i-1)%10)
 if p==22:
  for key in data:
   data[key]=enc(insert_left([] if key=='_' else list(map(int,key.split()))))
 if p in (24,25):
  # Limit the oracle to the requested subtree, using the bounds from its ancestors.
  prefix,extreme=('min',min) if p==24 else ('max',max)
  queries=[(5,[5]), (0,[0,lo,hi]), (lo,[0,lo,hi]), (hi,[0,lo,hi]),
           (6,[15,6,18,3,7,17,20,2,4,13,9]), (18,[15,6,18,3,7,17,20,2,4,13,9]),
           (7,[15,6,18,3,7,17,20,2,4,13,9]), (13,[15,6,18,3,7,17,20,2,4,13,9])]
  for a in [list(range(-30,31)),list(range(30,-31,-1))]:
   queries.extend((x,a) for x in [a[0],0,a[-1]])
  rng=Random(24125)
  for j in range(18):
   a=rng.sample(range(-500,501),10+3*j)
   queries.append((a[j%5],a))
  for x,a in queries:
   lower,upper=lo-1,hi+1
   for y in a:
    if y==x:break
    if lower<y<upper:
     if y<x:lower=y
     else:upper=y
   data[prefix+' '+seq([x]+a)]=str(extreme(y for y in a if lower<y<upper))
 if k=='P42-A':
  cross=[(0,0,1,[0,0]),(1,2,4,[80,-2,-1,-4,-1,90]),(0,1,3,[0,1,1,0]),(0,0,1,[-1,-5])]
  while len(cross)<36:
   v=[r.randint(-8,8) for _ in range(r.randint(5,21))]
   mid=r.randrange(1,len(v)-2)
   cross.append((r.randint(0,mid),mid,r.randint(mid+1,len(v)-1),v))
  for left,mid,right,v in cross:
   bestsum,i,negj=max((sum(v[i:j+1]),i,-j) for i in range(left,mid+1) for j in range(mid+1,right+1))
   data[f'cross {left} {mid} {right} | '+seq(v)]=str([i,-negj,bestsum])
 assert len(data)==(100 if k=='P42-A' else {8:136,24:96,25:96,29:13,35:10,39:45,40:225}.get(p,64)),(k,len(data))
 for name,vals in [('input',data.keys()),('expected',data.values())]:
  (dest/(name+'.dat')).write_text('\n'.join(vals)+'\n',encoding='utf-8',newline='\n')
 total+=len(data)
print('cases',total)
