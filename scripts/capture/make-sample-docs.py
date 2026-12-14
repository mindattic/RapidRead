"""Builds one small sample document per supported format, for an on-device import smoke test."""
import os, sys, zipfile

out = sys.argv[1]
os.makedirs(out, exist_ok=True)
P1 = "The quick brown fox reads at four hundred words per minute."
P2 = "Every format should arrive here as clean paragraphs, in order."

def w(name, data, mode="w"):
    with open(os.path.join(out, name), mode, **({} if "b" in mode else {"encoding": "utf-8"})) as f:
        f.write(data)

w("sample.txt", f"TXT sample.\n\n{P1}\n\n{P2}\n")
w("sample.md", f"# Markdown sample\n\n**{P1}** See [the link](https://example.com).\n\n- {P2}\n")
w("sample.html", f"<html><head><title>HTML sample</title><script>var junk=1;</script></head><body><nav>Menu Home About</nav><article><h1>HTML sample</h1><p>{P1}</p><p>{P2} &amp; done.</p></article><footer>Footer junk</footer></body></html>")
w("sample.rtf", r"{\rtf1\ansi{\fonttbl{\f0 Times;}}{\colortbl;\red0\green0\blue0;}\f0 RTF sample.\par " + P1 + r"\par " + P2 + r" caf\'e9.\par}")

with zipfile.ZipFile(os.path.join(out, "sample.docx"), "w") as z:
    z.writestr("[Content_Types].xml", '<?xml version="1.0"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"/>')
    z.writestr("docProps/core.xml", '<?xml version="1.0"?><cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>DOCX sample</dc:title></cp:coreProperties>')
    z.writestr("word/document.xml", f'<?xml version="1.0"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>DOCX sample.</w:t></w:r></w:p><w:p><w:r><w:t xml:space="preserve">{P1} </w:t></w:r></w:p><w:p><w:r><w:t>{P2}</w:t></w:r></w:p></w:body></w:document>')

with zipfile.ZipFile(os.path.join(out, "sample.odt"), "w") as z:
    z.writestr("mimetype", "application/vnd.oasis.opendocument.text", compress_type=zipfile.ZIP_STORED)
    z.writestr("meta.xml", '<?xml version="1.0"?><office:document-meta xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:dc="http://purl.org/dc/elements/1.1/"><office:meta><dc:title>ODT sample</dc:title></office:meta></office:document-meta>')
    z.writestr("content.xml", f'<?xml version="1.0"?><office:document-content xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0"><office:body><office:text><text:h>ODT sample.</text:h><text:p>{P1}</text:p><text:p>{P2}</text:p></office:text></office:body></office:document-content>')

with zipfile.ZipFile(os.path.join(out, "sample.epub"), "w") as z:
    z.writestr("mimetype", "application/epub+zip", compress_type=zipfile.ZIP_STORED)
    z.writestr("META-INF/container.xml", '<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>')
    z.writestr("OEBPS/content.opf", '<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>EPUB sample</dc:title></metadata><manifest><item id="c1" href="c1.xhtml" media-type="application/xhtml+xml"/><item id="c2" href="c2.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/><itemref idref="c2"/></spine></package>')
    z.writestr("OEBPS/c1.xhtml", f'<html xmlns="http://www.w3.org/1999/xhtml"><head><title>c1</title></head><body><h1>Chapter one.</h1><p>{P1}</p></body></html>')
    z.writestr("OEBPS/c2.xhtml", f'<html xmlns="http://www.w3.org/1999/xhtml"><head><title>c2</title></head><body><h1>Chapter two.</h1><p>{P2}</p></body></html>')

# Minimal one-page PDF with real text, offsets computed so PDFBox can read the xref.
content = f"BT /F1 12 Tf 72 720 Td (PDF sample. {P1}) Tj 0 -20 Td ({P2}) Tj ET".encode()
objs = [
    b"<< /Type /Catalog /Pages 2 0 R >>",
    b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>",
    b"<< /Length %d >>\nstream\n" % len(content) + content + b"\nendstream",
    b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
]
pdf = bytearray(b"%PDF-1.4\n")
offsets = []
for i, o in enumerate(objs, 1):
    offsets.append(len(pdf))
    pdf += b"%d 0 obj\n" % i + o + b"\nendobj\n"
xref = len(pdf)
pdf += b"xref\n0 %d\n0000000000 65535 f \n" % (len(objs) + 1)
for off in offsets:
    pdf += b"%010d 00000 n \n" % off
pdf += b"trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n" % (len(objs) + 1, xref)
w("sample.pdf", bytes(pdf), "wb")
print("ok", sorted(os.listdir(out)))
