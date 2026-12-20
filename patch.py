import struct,sys
p=sys.argv[1]; b=open(p,'rb').read()
a,n=struct.pack('<I',0x010104ec),struct.pack('<I',0x0101060f)
assert b.count(a)==1
open(p,'wb').write(b.replace(a,n))
