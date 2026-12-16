# Атрибуты новее API 23, которых не знает aapt: подменяем номера в таблице ресурсов манифеста
import sys,zipfile,struct
src,dex,out=sys.argv[1:]; M={0x010104f0:0x010104f7, 0x010104f1:0x01010603}  # supportsPictureInPicture, requestLegacyExternalStorage
N={'supportsAssist':'supportsPictureInPicture','supportsLaunchVoiceAssistFromKeyguard':'requestLegacyExternalStorage'}
zi=zipfile.ZipFile(src); zo=zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED)
for i in zi.infolist():
    d=zi.read(i)
    if i.filename=='AndroidManifest.xml':
        b=bytearray(d);p=8;done=0
        while p<len(b):
            t,hs,sz=struct.unpack_from('<HHI',b,p)
            if t==0x0180:
                for q in range(p+8,p+sz,4):
                    v,=struct.unpack_from('<I',b,q)
                    if v in M: struct.pack_into('<I',b,q,M[v]);done+=1
            p+=sz
        assert done==2,done; d=bytes(b)
    zo.writestr(zipfile.ZipInfo(i.filename),d,zipfile.ZIP_STORED if i.filename.endswith(('.arsc','.png')) else zipfile.ZIP_DEFLATED)
zo.writestr(zipfile.ZipInfo('classes.dex'),open(dex,'rb').read(),zipfile.ZIP_DEFLATED); zo.close()
