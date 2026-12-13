"""
สร้างไฟล์ทดสอบสำหรับ UAT ของตัว scan file upload

ทุกไฟล์ไม่มีโค้ดที่ทำงานได้จริง: มีแค่ magic number, header, ชื่อไฟล์ หรือ keyword
ที่ตัว scanner ควรจับได้ ส่วนเนื้อหาที่เหลือเป็นข้อความ "UAT-MARKER" ธรรมดา

วิธีรัน (จากโฟลเดอร์นี้):
    python generate.py            # สร้างไฟล์ทั้งหมดลง ./files
    python generate.py --large    # สร้างไฟล์ขนาดใหญ่ (11 MB) เพิ่มด้วย
"""

import argparse
import io
import struct
import sys
import zipfile
import zlib
from pathlib import Path

OUT = Path(__file__).resolve().parent / "files"
MARK = b"UAT-MARKER: test file for upload scanner, contains no executable code.\n"


# ---------- ไฟล์ปกติที่ถูกต้อง (ใช้ซ้ำในหลายเคส) ----------

def png_1x1() -> bytes:
    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    ihdr = struct.pack(">IIBBBBB", 1, 1, 8, 2, 0, 0, 0)          # 1x1, RGB
    idat = zlib.compress(b"\x00\xff\xff\xff")                      # 1 white pixel
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")


def gif_1x1() -> bytes:
    return bytes.fromhex(
        "474946383961010001008000"     # GIF89a, 1x1, global color table
        "00ffffff000000"               # 2 colors
        "2c00000000010001000002024401003b"
    )


def jpeg_min() -> bytes:
    # JPEG ขนาดเล็กสุดที่ decoder ทั่วไปเปิดได้ (1x1 สีเทา)
    return bytes.fromhex(
        "ffd8ffe000104a46494600010100000100010000"
        "ffdb004300" + "01" * 64 +
        "ffc0000b080001000101011100"
        "ffc4001f0000010501010101010100000000000000000102030405060708090a0b"
        "ffc400b5100002010303020403050504040000017d01020300041105122131410613516107227114328191a1082342b1c11552d1f02433627282090a161718191a25262728292a3435363738393a434445464748494a535455565758595a636465666768696a737475767778797a838485868788898a92939495969798999aa2a3a4a5a6a7a8a9aab2b3b4b5b6b7b8b9bac2c3c4c5c6c7c8c9cad2d3d4d5d6d7d8d9dae1e2e3e4e5e6e7e8e9eaf1f2f3f4f5f6f7f8f9fa"
        "ffda0008010100003f00d2cf20"
        "ffd9"
    )


def pdf_doc(extra_catalog: str = "", extra_objs: str = "") -> bytes:
    body = (
        "%PDF-1.4\n"
        f"1 0 obj << /Type /Catalog /Pages 2 0 R {extra_catalog}>> endobj\n"
        "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n"
        "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 200 200] >> endobj\n"
        f"{extra_objs}"
        "trailer << /Root 1 0 R >>\n%%EOF\n"
    )
    return body.encode()


def zip_bytes(entries: dict[str, bytes], method=zipfile.ZIP_DEFLATED) -> bytes:
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", method) as z:
        for name, data in entries.items():
            z.writestr(zipfile.ZipInfo(name), data, compress_type=method)
    return buf.getvalue()


def ooxml(main_part: str, content_type: str, extra: dict[str, bytes] | None = None) -> bytes:
    """โครง Office Open XML (docx/xlsx) แบบน้อยที่สุด"""
    entries = {
        "[Content_Types].xml": (
            '<?xml version="1.0" encoding="UTF-8"?>'
            '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
            '<Default Extension="xml" ContentType="application/xml"/>'
            '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
            f'<Override PartName="/{main_part}" ContentType="{content_type}"/>'
            '</Types>'
        ).encode(),
        "_rels/.rels": (
            '<?xml version="1.0" encoding="UTF-8"?>'
            '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
            '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" '
            f'Target="{main_part}"/></Relationships>'
        ).encode(),
        main_part: b'<?xml version="1.0" encoding="UTF-8"?><root>UAT-MARKER</root>',
    }
    entries.update(extra or {})
    return zip_bytes(entries)


# Header ปลอมของไฟล์ executable: มีแค่ signature ตามด้วยข้อความ ไม่มีโค้ดเครื่อง
FAKE_PE = b"MZ" + b"\x00" * 58 + struct.pack("<I", 64) + b"PE\x00\x00" + MARK
FAKE_ELF = b"\x7fELF\x02\x01\x01" + b"\x00" * 9 + MARK
FAKE_MACHO = b"\xcf\xfa\xed\xfe" + MARK
FAKE_CLASS = b"\xca\xfe\xba\xbe" + MARK
FAKE_SH = b"#!/bin/sh\n# " + MARK
FAKE_PHP = b"<?php /* " + MARK.strip() + b" */ ?>\n"
FAKE_JSP = b"<%-- " + MARK.strip() + b" --%>\n"
FAKE_HTML = b"<!DOCTYPE html><html><body><!-- " + MARK.strip() + b" --></body></html>\n"

# EICAR: สตริงมาตรฐานของอุตสาหกรรมสำหรับทดสอบ antivirus (ไม่มีอันตราย ทุก AV ถูกออกแบบให้จับ)
EICAR = rb"X5O!P%@AP[4\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*"


# ---------- รายการเคส: (โฟลเดอร์, ชื่อไฟล์, เนื้อหา, ผลที่คาด, คำอธิบาย) ----------

def cases(large: bool):
    c = []
    add = lambda folder, name, data, expect, note: c.append((folder, name, data, expect, note))

    # 01 ไฟล์ปกติ: ต้องผ่าน (ถ้าไม่ผ่าน = false positive)
    g = "01-valid"
    add(g, "valid.png", png_1x1(), "ACCEPT", "PNG 1x1 ถูกต้อง")
    add(g, "valid.jpg", jpeg_min(), "ACCEPT", "JPEG 1x1 ถูกต้อง")
    add(g, "valid.gif", gif_1x1(), "ACCEPT", "GIF 1x1 ถูกต้อง")
    add(g, "valid.pdf", pdf_doc(), "ACCEPT", "PDF หน้าเดียว ไม่มี action")
    add(g, "valid.txt", MARK, "ACCEPT", "ข้อความธรรมดา")
    add(g, "valid.csv", b"id,name,amount\n1,Alice,100\n2,Bob,200\n", "ACCEPT", "CSV ธรรมดา")
    add(g, "valid.zip", zip_bytes({"readme.txt": MARK}), "ACCEPT", "ZIP มีไฟล์ txt หนึ่งไฟล์")
    add(g, "valid.docx", ooxml("word/document.xml",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"),
        "ACCEPT", "DOCX โครงพื้นฐาน ไม่มี macro")
    add(g, "VALID-UPPER.PNG", png_1x1(), "ACCEPT", "นามสกุลตัวพิมพ์ใหญ่ ควรผ่านเหมือนตัวเล็ก")

    # 02 นามสกุลไม่ตรงกับ magic number
    g = "02-magic-mismatch"
    add(g, "exe-as-image.jpg", FAKE_PE, "REJECT", "เนื้อหาขึ้นต้น MZ/PE (Windows executable) แต่ตั้งชื่อ .jpg")
    add(g, "exe-as-document.pdf", FAKE_PE, "REJECT", "MZ header แต่ตั้งชื่อ .pdf")
    add(g, "elf-as-image.png", FAKE_ELF, "REJECT", "ELF header (Linux executable) แต่ตั้งชื่อ .png")
    add(g, "macho-as-image.gif", FAKE_MACHO, "REJECT", "Mach-O header (macOS executable) แต่ตั้งชื่อ .gif")
    add(g, "javaclass-as-image.jpg", FAKE_CLASS, "REJECT", "CAFEBABE (Java class) แต่ตั้งชื่อ .jpg")
    add(g, "pdf-as-image.png", pdf_doc(), "REJECT", "PDF จริงแต่ตั้งชื่อ .png")
    add(g, "png-as-document.pdf", png_1x1(), "REJECT", "PNG จริงแต่ตั้งชื่อ .pdf")
    add(g, "zip-as-document.pdf", zip_bytes({"a.txt": MARK}), "REJECT", "ZIP แต่ตั้งชื่อ .pdf")
    add(g, "zip-as-image.jpg", zip_bytes({"a.txt": MARK}), "REJECT", "ZIP แต่ตั้งชื่อ .jpg")
    add(g, "html-as-text.txt", FAKE_HTML, "REJECT", "HTML แต่ตั้งชื่อ .txt (เสี่ยง stored XSS ถ้าเสิร์ฟกลับ)")
    add(g, "php-as-image.jpg", FAKE_PHP, "REJECT", "ขึ้นต้นด้วย <?php แต่ตั้งชื่อ .jpg")
    add(g, "shell-as-text.txt", FAKE_SH, "REVIEW", "ขึ้นต้น #!/bin/sh ตั้งชื่อ .txt (ขึ้นกับ policy)")
    add(g, "text-as-image.png", MARK, "REJECT", "ข้อความล้วน ไม่มี PNG signature")
    add(g, "jpeg-as-image.png", jpeg_min(), "REVIEW", "JPEG จริงแต่ตั้งชื่อ .png (ภาพจริง แต่ไม่ตรงนามสกุล)")

    # 03 นามสกุลต้องห้าม / หลอกด้วยชื่อไฟล์
    g = "03-filename-tricks"
    add(g, "report.pdf.exe", FAKE_PE, "REJECT", "double extension ลงท้าย .exe")
    add(g, "photo.jpg.php", FAKE_PHP, "REJECT", "double extension ลงท้าย .php")
    add(g, "photo.php.jpg", FAKE_PHP, "REJECT", "นามสกุลสุดท้าย .jpg แต่มี .php ตรงกลาง และเนื้อหาเป็น PHP")
    add(g, "shell.PhP", FAKE_PHP, "REJECT", "สลับตัวพิมพ์ เลี่ยง blacklist")
    add(g, "page.phtml", FAKE_PHP, "REJECT", "นามสกุลทางเลือกของ PHP")
    add(g, "page.php5", FAKE_PHP, "REJECT", "นามสกุลทางเลือกของ PHP")
    add(g, "page.jsp", FAKE_JSP, "REJECT", "JSP")
    add(g, "page.jspx", FAKE_JSP, "REJECT", "JSPX")
    add(g, "page.html", FAKE_HTML, "REJECT", "HTML")
    add(g, "script.sh", FAKE_SH, "REJECT", "shell script")
    add(g, "run.bat", b"@REM " + MARK, "REJECT", "Windows batch")
    add(g, "run.ps1", b"# " + MARK, "REJECT", "PowerShell")
    add(g, "app.jar", zip_bytes({"META-INF/MANIFEST.MF": b"Manifest-Version: 1.0\n", "readme.txt": MARK}),
        "REJECT", "JAR (ZIP + META-INF)")
    add(g, "web.config", b"<?xml version=\"1.0\"?><configuration><!-- " + MARK.strip() + b" --></configuration>\n",
        "REJECT", "ไฟล์ config ของ IIS")
    add(g, ".htaccess", b"# " + MARK, "REJECT", "ไฟล์ config ของ Apache")
    add(g, "photo.jpg.", jpeg_min(), "REVIEW", "ลงท้ายด้วยจุด (Windows ตัดจุดทิ้งตอนเซฟ)")
    add(g, "photo.jpg ", jpeg_min(), "REVIEW", "ลงท้ายด้วยช่องว่าง")
    add(g, "invoice\u202egpj.exe", FAKE_PE, "REJECT", "มี Unicode RTL override (U+202E) ทำให้แสดงผลเหมือน invoiceexe.jpg")
    add(g, "a" * 200 + ".png", png_1x1(), "REVIEW", "ชื่อไฟล์ยาวมาก (204 ตัวอักษร)")
    add(g, "no-extension", png_1x1(), "REVIEW", "ไม่มีนามสกุล")
    add(g, "..%2f..%2fpath-traversal.png", png_1x1(), "REJECT", "ชื่อไฟล์มี ../ แบบ URL-encoded")

    # 04 ไฟล์ที่ถูกต้องตามประเภท แต่มี keyword/ส่วนที่เสี่ยงซ่อนอยู่ (polyglot)
    g = "04-embedded-content"
    add(g, "gif-with-script.gif", gif_1x1() + b"<script>/* UAT-MARKER */</script>", "REJECT",
        "GIF ถูกต้อง แต่ต่อท้ายด้วย <script>")
    add(g, "png-with-php.png", png_1x1() + FAKE_PHP, "REJECT", "PNG ถูกต้อง แต่ต่อท้ายด้วย <?php")
    add(g, "jpeg-with-php-comment.jpg",
        jpeg_min()[:2] + b"\xff\xfe" + struct.pack(">H", len(FAKE_PHP) + 2) + FAKE_PHP + jpeg_min()[2:],
        "REJECT", "JPEG มี <?php อยู่ใน COM segment")
    add(g, "jpeg-with-trailing-zip.jpg", jpeg_min() + zip_bytes({"hidden.txt": MARK}), "REJECT",
        "JPEG ถูกต้อง แต่มี ZIP ต่อท้ายหลัง FFD9")
    add(g, "pdf-with-javascript.pdf",
        pdf_doc("/OpenAction 4 0 R ", "4 0 obj << /Type /Action /S /JavaScript /JS (/* UAT-MARKER */) >> endobj\n"),
        "REJECT", "PDF มี /OpenAction + /JavaScript (เนื้อหาเป็น comment ว่าง)")
    add(g, "pdf-with-launch.pdf",
        pdf_doc("/OpenAction 4 0 R ", "4 0 obj << /Type /Action /S /Launch /F (UAT-MARKER.txt) >> endobj\n"),
        "REJECT", "PDF มี /Launch action")
    add(g, "pdf-with-embedded-file.pdf",
        pdf_doc("/Names << /EmbeddedFiles << /Names [(a.txt) 4 0 R] >> >> ",
                "4 0 obj << /Type /Filespec /F (a.txt) >> endobj\n"),
        "REVIEW", "PDF มี /EmbeddedFiles")
    add(g, "svg-with-script.svg",
        b'<svg xmlns="http://www.w3.org/2000/svg" width="1" height="1"><script>/* UAT-MARKER */</script></svg>\n',
        "REJECT", "SVG มี <script>")
    add(g, "svg-with-onload.svg",
        b'<svg xmlns="http://www.w3.org/2000/svg" width="1" height="1" onload="void(0)"></svg>\n',
        "REJECT", "SVG มี event handler onload")
    add(g, "xml-with-doctype.xml",
        b'<?xml version="1.0"?>\n<!DOCTYPE r [<!ENTITY uat "UAT-MARKER">]>\n<r>&uat;</r>\n',
        "REJECT", "XML มี DOCTYPE/ENTITY (สัญลักษณ์ของ XXE, ใช้ entity ภายในเท่านั้น)")
    add(g, "docm-with-macro-part.docm", ooxml("word/document.xml",
        "application/vnd.ms-word.document.macroEnabled.main+xml",
        {"word/vbaProject.bin": MARK}), "REJECT", "DOCM มี part ชื่อ vbaProject.bin (เนื้อหาเป็นข้อความ)")
    add(g, "docx-with-macro-part.docx", ooxml("word/document.xml",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml",
        {"word/vbaProject.bin": MARK}), "REJECT", "นามสกุล .docx แต่แอบมี vbaProject.bin")
    add(g, "csv-formula.csv", b"id,name\n1,=1+1\n2,+1+1\n3,-1+1\n4,@SUM(1)\n", "REVIEW",
        "CSV มีเซลล์ขึ้นต้น = + - @ (CSV/formula injection)")
    add(g, "html-in-text.txt", b"hello <script>/* UAT-MARKER */</script>\n", "REVIEW",
        "ไฟล์ txt มี <script> ปนอยู่")

    # 05 ไฟล์บีบอัด
    g = "05-archive"
    add(g, "zip-slip.zip", zip_bytes({"../../uat-zip-slip.txt": MARK}), "REJECT",
        "entry ใน ZIP มี path ../../ (zip slip)")
    add(g, "zip-absolute-path.zip", zip_bytes({"/tmp/uat-absolute.txt": MARK}), "REJECT",
        "entry ใน ZIP เป็น absolute path")
    add(g, "zip-with-exe.zip", zip_bytes({"readme.txt": MARK, "setup.exe": FAKE_PE}), "REJECT",
        "ZIP มีไฟล์ .exe (header ปลอม) อยู่ข้างใน")
    add(g, "zip-with-renamed-exe.zip", zip_bytes({"photo.jpg": FAKE_PE}), "REJECT",
        "ZIP มี photo.jpg ที่เนื้อหาเป็น MZ")
    nested = zip_bytes({"level5.txt": MARK})
    for i in range(4, 0, -1):
        nested = zip_bytes({f"level{i}.zip": nested})
    add(g, "zip-nested-5.zip", nested, "REVIEW", "ZIP ซ้อนกัน 5 ชั้น")
    add(g, "zip-high-ratio.zip", zip_bytes({"zeros.bin": b"\x00" * (5 * 1024 * 1024)}), "REVIEW",
        "ZIP ขนาดเล็ก แตกได้ 5 MB (ratio สูง ใช้ทดสอบ limit, ไม่ใช่ zip bomb)")
    add(g, "zip-many-entries.zip", zip_bytes({f"f{i:04}.txt": b"x" for i in range(2000)}), "REVIEW",
        "ZIP มี 2,000 entries")
    add(g, "zip-eicar.zip", zip_bytes({"eicar.com": EICAR}), "REJECT", "ZIP มี EICAR อยู่ข้างใน")

    # 06 ขนาด / โครงสร้างผิดปกติ
    g = "06-size-structure"
    add(g, "empty.png", b"", "REJECT", "ไฟล์ 0 byte")
    add(g, "empty.txt", b"", "REVIEW", "ไฟล์ 0 byte (txt)")
    add(g, "png-signature-only.png", b"\x89PNG\r\n\x1a\n", "REJECT", "มีแค่ PNG signature 8 byte ไม่มี chunk")
    add(g, "pdf-header-only.pdf", b"%PDF-1.4\n", "REJECT", "มีแค่ header ไม่มี %%EOF")
    add(g, "png-corrupt-body.png", png_1x1()[:20] + b"\x00" * 40, "REJECT", "PNG signature ถูก แต่ body เสีย")
    add(g, "pdf-header-offset.pdf", b"\n" * 600 + pdf_doc(), "REVIEW",
        "%PDF ไม่ได้อยู่ byte แรก (reader บางตัวยังเปิดได้)")

    # 07 EICAR สำหรับทดสอบ antivirus engine
    g = "07-antivirus"
    add(g, "eicar.com", EICAR, "REJECT", "EICAR test string")
    add(g, "eicar.txt", EICAR, "REJECT", "EICAR นามสกุล .txt")
    add(g, "eicar-as-image.jpg", EICAR, "REJECT", "EICAR ตั้งชื่อ .jpg")

    if large:
        add("06-size-structure", "large-11mb.png", png_1x1() + b"\x00" * (11 * 1024 * 1024), "REJECT",
            "ไฟล์ใหญ่เกิน limit (ปรับตาม limit จริงของระบบ)")
    return c


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--large", action="store_true", help="สร้างไฟล์ 11 MB เพิ่ม")
    args = ap.parse_args()

    rows = []
    for folder, name, data, expect, note in cases(args.large):
        path = OUT / folder / name
        path.parent.mkdir(parents=True, exist_ok=True)
        try:
            # Windows ตัดจุด/ช่องว่างท้ายชื่อไฟล์ทิ้ง ต้องใช้ \\?\ prefix
            target = "\\\\?\\" + str(path) if sys.platform == "win32" else str(path)
            with open(target, "wb") as f:
                f.write(data)
            rows.append((folder, name, len(data), expect, note))
        except OSError as e:
            print(f"skip {folder}/{name!r}: {e}")

    manifest = OUT / "manifest.csv"
    with open(manifest, "w", encoding="utf-8-sig", newline="") as f:
        f.write("folder,filename,size_bytes,expected,description\n")
        for folder, name, size, expect, note in rows:
            esc = lambda s: '"' + str(s).replace('"', '""') + '"'
            f.write(",".join([folder, esc(name), str(size), expect, esc(note)]) + "\n")
    print(f"wrote {len(rows)} files to {OUT}")
    print(f"manifest: {manifest}")


if __name__ == "__main__":
    main()
