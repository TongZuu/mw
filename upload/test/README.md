# ไฟล์ทดสอบ UAT สำหรับ scan file upload

ไฟล์ทุกไฟล์ในนี้**ไม่มีโค้ดที่ทำงานได้จริง** มีแค่ magic number, header, ชื่อไฟล์ หรือ keyword
ที่เลียนแบบลักษณะของไฟล์อันตราย ส่วนเนื้อหาที่เหลือเป็นข้อความ `UAT-MARKER` ธรรมดา
ตัวอย่างเช่น `exe-as-image.jpg` มีแค่ header `MZ`/`PE` ตามด้วยข้อความ ไม่มีโค้ดเครื่องเลย

## สร้างไฟล์ใหม่

```powershell
python generate.py
```

```powershell
python generate.py --large
```

`--large` สร้างไฟล์ 11 MB เพิ่ม (ไว้ทดสอบ size limit) ไฟล์จะถูกเขียนลง `files/`
และมี `files/manifest.csv` ที่บอกผลที่คาดของแต่ละไฟล์

## ผลที่คาด

| ค่า | ความหมาย |
|---|---|
| `ACCEPT` | ต้องผ่าน ถ้าโดน reject คือ false positive |
| `REJECT` | ต้องถูกปฏิเสธ |
| `REVIEW` | ขึ้นกับ policy ของระบบ ให้ทีมตัดสินใจก่อนว่าจะผ่านหรือไม่ |

## กลุ่มเคส

| โฟลเดอร์ | ทดสอบอะไร |
|---|---|
| `01-valid` | ไฟล์ปกติ (PNG, JPG, GIF, PDF, TXT, CSV, ZIP, DOCX) ต้องผ่านทั้งหมด |
| `02-magic-mismatch` | นามสกุลไม่ตรงกับ magic number เช่น header ของ EXE/ELF/Mach-O/Java class แต่ตั้งชื่อเป็นรูป |
| `03-filename-tricks` | double extension, สลับตัวพิมพ์, นามสกุลทางเลือก (`.phtml`, `.php5`), `.htaccess`, `web.config`, Unicode RTL override, จุด/ช่องว่างท้ายชื่อ, ชื่อยาวมาก, `../` ในชื่อ |
| `04-embedded-content` | ไฟล์ที่ถูกต้องตามประเภท แต่มี keyword เสี่ยงซ่อน เช่น GIF + `<script>`, JPEG ที่มี `<?php` ใน comment, PDF ที่มี `/JavaScript` หรือ `/Launch`, SVG ที่มี `<script>`/`onload`, XML ที่มี DOCTYPE, Office ที่มี `vbaProject.bin`, CSV formula |
| `05-archive` | zip slip (`../../`), absolute path, ZIP ที่มี EXE ข้างใน, ซ้อน 5 ชั้น, compression ratio สูง (5 MB), 2,000 entries, EICAR ใน ZIP |
| `06-size-structure` | ไฟล์ 0 byte, มีแค่ signature, body เสีย, `%PDF` ไม่อยู่ byte แรก |
| `07-antivirus` | EICAR test string มาตรฐาน ใช้ทดสอบว่า antivirus engine ทำงาน |

รายละเอียดรายไฟล์อยู่ใน `files/manifest.csv`

## ข้อควรระวัง

- **EICAR**: antivirus บนเครื่อง (เช่น Windows Defender) อาจ quarantine ไฟล์ใน `07-antivirus`
  และ `05-archive/zip-eicar.zip` ถ้าไฟล์หาย ให้รัน `generate.py` ใหม่ หรือเพิ่มโฟลเดอร์นี้เป็น exclusion
  ชั่วคราวระหว่าง UAT
- **ชื่อไฟล์ที่ลงท้ายด้วยจุดหรือช่องว่าง** (`photo.jpg.`, `photo.jpg `): Explorer และ browser
  บางตัวจะตัดทิ้งตอนเลือกไฟล์ ควรส่งผ่าน Postman, curl หรือ proxy อย่าง Burp
- **เคสที่ทำเป็นไฟล์ไม่ได้ ต้องทดสอบที่ระดับ request** (ใช้ Postman, curl หรือ Burp แก้ request):
  - `Content-Type` ปลอม เช่น ส่ง `valid.txt` แต่ตั้ง `Content-Type: image/png`
  - null byte ในชื่อไฟล์ เช่น `filename="shell.php%00.jpg"` (Windows สร้างไฟล์ชื่อนี้ไม่ได้)
  - path ใน `filename` เช่น `filename="../../etc/x.png"` หรือ `filename="C:\\x.png"`
  - ส่ง field `file` หลายตัวใน request เดียว
- ปรับผลที่คาดของ `REVIEW` และขนาดใน `--large` ให้ตรงกับ limit จริงของระบบก่อนเริ่ม UAT
