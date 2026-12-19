import zipfile
from pathlib import Path
out=Path(__file__).with_name("sample.epub")
paragraphs="".join(f"<p>Paragraph {i}. The quiet library invited the reader to stay. Words moved slowly, like small windows opening onto other worlds. The passage of time appeared in the afternoon light as it crossed the desk.</p>" for i in range(1,72))
files={
"META-INF/container.xml":'''<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>''',
"OEBPS/content.opf":'''<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="id">qr-test</dc:identifier><dc:title>Paper and Silence</dc:title><dc:creator>QuietReader</dc:creator><dc:language>en</dc:language><meta property="dcterms:modified">2026-12-18T00:00:00Z</meta></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/><item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/><item id="c2" href="ch2.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/><itemref idref="c2"/></spine></package>''',
"OEBPS/nav.xhtml":'''<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>Contents</title></head><body><nav epub:type="toc"><ol><li><a href="ch1.xhtml">The beginning</a></li><li><a href="ch2.xhtml#window">The window</a></li></ol></nav></body></html>''',
"OEBPS/ch1.xhtml":f'''<html xmlns="http://www.w3.org/1999/xhtml" lang="en"><head><title>The beginning</title></head><body><h1>The beginning</h1>{paragraphs}<p><a href="ch2.xhtml#window">Next section</a></p></body></html>''',
"OEBPS/ch2.xhtml":'''<html xmlns="http://www.w3.org/1999/xhtml" lang="en"><head><title>The window</title></head><body><h1 id="window">The window</h1><p>Rare word: constellation. Time seemed to pass slowly in the café.</p><p>End of the test book.</p></body></html>'''
}
with zipfile.ZipFile(out,"w") as z:
 z.writestr("mimetype","application/epub+zip",compress_type=zipfile.ZIP_STORED)
 for n,s in files.items():z.writestr(n,s,compress_type=zipfile.ZIP_DEFLATED)
print(out)
