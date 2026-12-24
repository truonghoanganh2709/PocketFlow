# TÀI LIỆU NGHIỆP VỤ – PocketFlow (Personal Expense Tracker)

> Nguồn: [Requirement.md](Requirement.md) (Đề tài 2) và các quyết định đã chốt trong `specs/002-pocketflow-personal-expense-tracker/spec.md`.
> Nền tảng: Android native, **Java + XML**, chạy **offline**, giao diện **tiếng Việt**, tiền tệ **VND**.

---

## 1. Tổng quan

### 1.1. Bài toán
Sinh viên khó kiểm soát chi tiêu hằng ngày. Ứng dụng giúp **ghi chép khoản thu, khoản chi**, **xem tổng quan tài chính tháng** và **theo dõi ngân sách tháng**.

### 1.2. Mục tiêu
- Ghi lại nhanh một giao dịch (< 1 phút từ lúc mở app).
- Biết ngay trong tháng này: thu bao nhiêu, chi bao nhiêu, còn dư bao nhiêu, còn lại bao nhiêu so với ngân sách.
- Biết khoản chi lớn nhất và tiền đang "chảy" vào danh mục nào.
- Dữ liệu không mất khi đóng/mở app, xoay màn hình.

### 1.3. Phạm vi
| Trong phạm vi | Ngoài phạm vi |
|---|---|
| 1 người dùng, 1 thiết bị, không đăng nhập | Tài khoản, đăng nhập, đồng bộ cloud |
| Thêm / sửa / xóa / xem / lọc giao dịch | Giao dịch định kỳ (tự lặp) |
| Tổng quan tháng hiện tại, thống kê theo danh mục | Xuất Excel/PDF, biểu đồ nâng cao |
| Ngân sách riêng cho từng tháng | Nhiều ví/tài khoản, đa tiền tệ |
| Lưu SQLite + SharedPreferences | Danh mục do người dùng tự tạo |

### 1.4. Tác nhân
| Tác nhân | Mô tả |
|---|---|
| **Người dùng** (sinh viên) | Người duy nhất sử dụng app: nhập giao dịch, đặt ngân sách, xem thống kê. |
| **Hệ thống** | Kiểm tra dữ liệu, tính toán, lưu trữ SQLite / SharedPreferences. |

### 1.5. Thuật ngữ
| Thuật ngữ | Ý nghĩa |
|---|---|
| Giao dịch (Transaction) | Một khoản **Thu** (INCOME) hoặc **Chi** (EXPENSE). |
| Tháng hiện tại | Tháng dương lịch theo ngày giờ của thiết bị (từ ngày 1 đến ngày cuối tháng). |
| Số dư | Tổng thu tháng hiện tại − Tổng chi tháng hiện tại. |
| Ngân sách tháng | Mức chi tối đa người dùng đặt cho một tháng cụ thể. |
| Ngân sách còn lại | Ngân sách tháng hiện tại − Tổng chi tháng hiện tại (có thể âm = vượt ngân sách). |

---

## 2. Danh sách chức năng

| Mã | Chức năng | Màn hình | Mục Requirement |
|---|---|---|---|
| F01 | Xem tổng quan tài chính tháng | Tổng quan | 2, 3 |
| F02 | Thêm giao dịch | Thêm/Sửa | 3, 5 |
| F03 | Sửa giao dịch | Thêm/Sửa | 5 |
| F04 | Xóa giao dịch (có xác nhận) | Lịch sử, Thêm/Sửa | 5 |
| F05 | Chọn ngày giao dịch bằng DatePickerDialog | Thêm/Sửa | 4 |
| F06 | Xem lịch sử giao dịch (mới nhất trước) | Lịch sử | 3 |
| F07 | Lọc giao dịch: Tất cả / Thu / Chi | Lịch sử | 5, 6 |
| F08 | Duy trì bộ lọc khi Activity tạo lại / mở lại app | Lịch sử | 6 |
| F09 | Đặt / cập nhật ngân sách tháng | Tổng quan | 6 |
| F10 | Thống kê chi theo danh mục, khoản chi lớn nhất | Tổng quan | 2 |
| F11 | Lưu & đọc dữ liệu sau khi đóng/mở app | Toàn app | 6 |

```mermaid
flowchart LR
    D["Tổng quan (DashboardActivity)"] -->|"Intent: Thêm"| A["Thêm/Sửa (AddEditTransactionActivity)"]
    D -->|"Intent: Xem tất cả"| H["Lịch sử (TransactionHistoryActivity)"]
    D -->|"Intent + id: chạm giao dịch gần đây"| A
    H -->|"Intent + id: chạm 1 dòng"| A
    H -->|"Intent: nút Thêm"| A
    A -->|"Lưu thành công / Hủy -> finish()"| D
    A -->|"finish()"| H
```

---

## 3. Đặc tả nghiệp vụ chi tiết (Use Case)

### UC01 – Xem tổng quan tài chính (F01, F10)
- **Tác nhân:** Người dùng.
- **Kích hoạt:** Mở app (màn hình khởi động) hoặc quay lại từ màn hình khác.
- **Tiền điều kiện:** Không có.
- **Luồng chính:**
  1. Hệ thống đọc toàn bộ giao dịch từ SQLite vào `ArrayList<Transaction>`.
  2. Lọc ra các giao dịch thuộc **tháng hiện tại**.
  3. Tính: tổng thu, tổng chi, số dư, khoản chi lớn nhất, tổng chi theo từng danh mục.
  4. Đọc ngân sách của tháng hiện tại từ SharedPreferences, tính ngân sách còn lại.
  5. Hiển thị: nhãn tháng ("Tháng 12/2026"), Tổng thu, Tổng chi, Số dư, Ngân sách, Còn lại, Khoản chi lớn nhất, Danh sách chi theo danh mục, ~5 giao dịch gần nhất.
- **Luồng thay thế:**
  - 2a. Chưa có giao dịch nào trong tháng → các tổng hiển thị `0 ₫`, khoản chi lớn nhất hiển thị "Chưa có khoản chi nào", thống kê danh mục hiển thị trạng thái trống.
  - 4a. Chưa đặt ngân sách tháng này → hiển thị "Chưa đặt ngân sách" (KHÔNG hiển thị 0 ₫, vì "chưa đặt" khác "đặt bằng 0").
  - 4b. Chi vượt ngân sách → "Còn lại" hiển thị số âm (ví dụ `-250.000 ₫`), tô màu đỏ/cảnh báo.
- **Hậu điều kiện:** Không thay đổi dữ liệu. Số liệu được tính lại mỗi lần `onResume()`.

### UC02 – Thêm giao dịch (F02, F05)
- **Kích hoạt:** Nhấn nút "Thêm giao dịch" (FAB/Button) ở Tổng quan hoặc Lịch sử.
- **Luồng chính:**
  1. Hệ thống mở `AddEditTransactionActivity` ở **chế độ thêm** (không có `transaction_id` trong Intent). Tiêu đề "Thêm giao dịch".
  2. Mặc định: Loại = **Chi**, Ngày = **hôm nay**, danh mục = danh sách danh mục Chi.
  3. Người dùng nhập **Nội dung**, **Số tiền**, chọn **Loại** (Thu/Chi), chọn **Danh mục**, chọn **Ngày** (chạm ô ngày → `DatePickerDialog`).
  4. Nhấn **Lưu**.
  5. Hệ thống kiểm tra dữ liệu theo BR-01 → BR-07.
  6. Hợp lệ → `INSERT` vào SQLite → Toast "Đã lưu giao dịch" → `finish()` về màn hình trước, màn hình đó tải lại dữ liệu.
- **Luồng thay thế / ngoại lệ:**
  - 3a. Đổi Loại Thu ↔ Chi → danh sách danh mục đổi theo loại, danh mục cũ không còn hợp lệ bị bỏ chọn/đặt về mục đầu.
  - 5a. Dữ liệu không hợp lệ → hiển thị lỗi tiếng Việt ngay tại ô nhập (`setError`) hoặc Toast; **không ghi** DB; giữ nguyên dữ liệu đã nhập.
  - 6a. Ghi DB thất bại (exception) → thông báo "Không thể lưu giao dịch. Vui lòng thử lại"; không đóng màn hình; app không crash.
  - Nhấn **Hủy**/Back → đóng màn hình, không ghi gì.
- **Hậu điều kiện:** Có thêm đúng 1 bản ghi mới.

### UC03 – Sửa giao dịch (F03)
- **Kích hoạt:** Chạm vào một giao dịch trong Lịch sử (hoặc danh sách gần đây ở Tổng quan).
- **Luồng chính:**
  1. Hệ thống mở `AddEditTransactionActivity` với `putExtra("transaction_id", id)` → **chế độ sửa**, tiêu đề "Sửa giao dịch".
  2. Đọc giao dịch theo id, điền sẵn tất cả trường.
  3. Người dùng sửa, nhấn **Lưu** → kiểm tra như UC02 → `UPDATE ... WHERE id = ?` (giữ nguyên id, **không tạo bản ghi mới**).
- **Ngoại lệ:**
  - 2a. Không tìm thấy id (đã bị xóa) → thông báo "Giao dịch không tồn tại" và đóng màn hình.
  - Đổi loại giao dịch → bắt buộc chọn lại danh mục hợp lệ với loại mới.

### UC04 – Xóa giao dịch (F04)
- **Kích hoạt:** Nhấn giữ (long click) một dòng trong Lịch sử, **hoặc** nút "Xóa" trong màn hình Sửa.
- **Luồng chính:**
  1. Hệ thống hiển thị `AlertDialog`: "Bạn có chắc muốn xóa giao dịch «Nội dung – Số tiền»?" với nút **Xóa** / **Hủy**.
  2. Người dùng chọn **Xóa** → `DELETE WHERE id = ?` → Toast "Đã xóa giao dịch" → cập nhật danh sách (và tổng quan khi quay lại).
- **Luồng thay thế:** Chọn **Hủy** → đóng hộp thoại, không thay đổi gì.
- **Ngoại lệ:** Xóa thất bại → "Không thể xóa giao dịch"; bản ghi vẫn còn hiển thị.

### UC05 – Xem lịch sử giao dịch (F06)
- **Luồng chính:**
  1. Mở `TransactionHistoryActivity`, đọc bộ lọc đã lưu (mặc định **Tất cả**).
  2. Tải giao dịch, sắp xếp **ngày mới nhất trước** (cùng ngày: id lớn trước – đề xuất).
  3. Hiển thị bằng `RecyclerView`, mỗi dòng: Nội dung, Số tiền (có dấu `+` xanh cho Thu, `-` đỏ cho Chi), Loại/Danh mục, Ngày (`dd/MM/yyyy`).
- **Luồng thay thế:** Không có giao dịch phù hợp → hiển thị "Chưa có giao dịch nào" / "Không có giao dịch thu" / "Không có giao dịch chi".

### UC06 – Lọc giao dịch theo loại (F07, F08)
- **Luồng chính:**
  1. Người dùng chọn một trong 3 bộ lọc: **Tất cả / Thu / Chi** (RadioGroup, ChipGroup hoặc Spinner).
  2. Danh sách cập nhật ngay.
  3. Hệ thống lưu lựa chọn vào SharedPreferences (`history_filter`) và vào `onSaveInstanceState`.
- **Hậu điều kiện:** Xoay màn hình, Activity bị tạo lại, hoặc tắt/mở lại app → bộ lọc vẫn được chọn và áp dụng như cũ.

### UC07 – Đặt / cập nhật ngân sách tháng (F09)
- **Kích hoạt:** Nhấn "Đặt ngân sách" / biểu tượng sửa trên thẻ Ngân sách ở Tổng quan.
- **Luồng chính:**
  1. Hiển thị hộp thoại có ô nhập số (điền sẵn giá trị hiện tại nếu đã đặt).
  2. Người dùng nhập số tiền ≥ 0, nhấn **Lưu**.
  3. Hệ thống kiểm tra BR-10, lưu vào SharedPreferences với key `budget_yyyy-MM` của **tháng hiện tại**.
  4. Tổng quan cập nhật "Ngân sách" và "Còn lại".
- **Ngoại lệ:** Để trống / không phải số / số âm → "Ngân sách phải là số lớn hơn hoặc bằng 0", không lưu.
- **Ghi chú nghiệp vụ:** Mỗi tháng có ngân sách riêng; sang tháng mới, ngân sách ở trạng thái "Chưa đặt" cho đến khi người dùng đặt. Sửa tháng này không ảnh hưởng tháng khác. Không có chức năng chọn tháng khác để đặt ngân sách.

---

## 4. Quy tắc nghiệp vụ (Business Rules)

| Mã | Quy tắc |
|---|---|
| BR-01 | **Nội dung** bắt buộc; sau khi `trim()` không được rỗng; tối đa 100 ký tự (đề xuất). |
| BR-02 | **Số tiền** bắt buộc, là số nguyên VND, **> 0**. Không chấp nhận chữ, số âm, 0, rỗng. Giới hạn trên đề xuất: 999.999.999.999 ₫ (tránh tràn số). |
| BR-03 | **Loại** bắt buộc, chỉ nhận `INCOME` (Thu) hoặc `EXPENSE` (Chi). |
| BR-04 | **Danh mục** bắt buộc và **phải thuộc đúng loại**:<br>• Thu: Lương, Thưởng, Đầu tư, Thu nhập khác.<br>• Chi: Ăn uống, Di chuyển, Mua sắm, Giải trí, Hóa đơn, Sức khỏe, Học tập, Chi phí khác. |
| BR-05 | **Ngày** bắt buộc, chọn bằng DatePickerDialog; **không được là ngày tương lai** (đặt `setMaxDate(hôm nay)`, và kiểm tra lại khi lưu). |
| BR-06 | Mã giao dịch do SQLite tự sinh (AUTOINCREMENT), không thay đổi khi sửa. |
| BR-07 | Dữ liệu không hợp lệ → báo lỗi tiếng Việt, **không thay đổi** dữ liệu đã lưu. |
| BR-08 | Tổng quan chỉ tính các giao dịch thuộc **tháng hiện tại** của thiết bị. |
| BR-09 | Số dư = Tổng thu − Tổng chi (tháng hiện tại). Có thể âm. |
| BR-10 | Ngân sách tháng là số nguyên ≥ 0. "Chưa đặt" ≠ "đặt bằng 0". |
| BR-11 | Ngân sách còn lại = Ngân sách tháng hiện tại − Tổng chi tháng hiện tại; giữ nguyên dấu âm khi vượt. |
| BR-12 | Khoản chi lớn nhất: giao dịch Chi tháng hiện tại có số tiền lớn nhất; nếu bằng nhau lấy một giao dịch bất kỳ (đề xuất: giao dịch gặp đầu tiên). |
| BR-13 | Xóa luôn phải xác nhận; Hủy thì không thay đổi. |
| BR-14 | Lịch sử sắp xếp theo ngày giảm dần. |
| BR-15 | Bộ lọc mặc định là **Tất cả**; được lưu và khôi phục. |
| BR-16 | Mọi số tiền hiển thị theo định dạng VND tiếng Việt, ví dụ `1.500.000 ₫`. |
| BR-17 | Lỗi đọc/ghi lưu trữ phải được thông báo, không báo "thành công" giả, app không crash. |
| BR-18 | Toàn bộ chức năng hoạt động offline. |

---

## 5. Xử lý tính toán (Requirement mục 2)

Tất cả tính trên `ArrayList<Transaction>` bằng vòng lặp – đặt trong lớp nghiệp vụ, ví dụ `FinanceCalculator`. Không lưu sẵn tổng vào DB → thêm/sửa/xóa là số liệu tự đúng ở lần tính sau.

```java
// Lọc giao dịch tháng hiện tại
ArrayList<Transaction> monthList = new ArrayList<>();
for (Transaction t : all) {
    if (t.getDate().startsWith(currentMonthKey)) monthList.add(t); // currentMonthKey = "2026-12"
}

// 1. Tổng thu   2. Tổng chi
long totalIncome = 0, totalExpense = 0;
for (Transaction t : monthList) {
    if (t.getType().equals("INCOME")) totalIncome += t.getAmount();
    else                              totalExpense += t.getAmount();
}

// 3. Số dư
long balance = totalIncome - totalExpense;

// 4. Khoản chi lớn nhất
Transaction maxExpense = null;
for (Transaction t : monthList) {
    if (t.getType().equals("EXPENSE")
        && (maxExpense == null || t.getAmount() > maxExpense.getAmount())) {
        maxExpense = t;
    }
}

// 5. Thống kê chi theo danh mục
LinkedHashMap<String, Long> byCategory = new LinkedHashMap<>();
for (Transaction t : monthList) {
    if (t.getType().equals("EXPENSE")) {
        Long old = byCategory.get(t.getCategory());
        byCategory.put(t.getCategory(), (old == null ? 0 : old) + t.getAmount());
    }
}
// (Tùy chọn) sắp xếp danh mục theo số tiền giảm dần, hiển thị % = tiền danh mục / tổng chi * 100

// Ngân sách còn lại (nếu đã đặt)
long remaining = budget - totalExpense;
```

**Ví dụ kiểm chứng (tháng 12/2026):**

| Giao dịch | Loại | Danh mục | Số tiền |
|---|---|---|---|
| Lương part-time | Thu | Lương | 3.000.000 |
| Ăn trưa | Chi | Ăn uống | 35.000 |
| Đổ xăng | Chi | Di chuyển | 70.000 |
| Mua giáo trình | Chi | Học tập | 150.000 |
| Ăn tối | Chi | Ăn uống | 45.000 |

→ Tổng thu 3.000.000 ₫; Tổng chi 300.000 ₫; Số dư 2.700.000 ₫; Chi lớn nhất "Mua giáo trình – 150.000 ₫"; Ăn uống 80.000 ₫, Di chuyển 70.000 ₫, Học tập 150.000 ₫. Ngân sách 2.000.000 ₫ → Còn lại 1.700.000 ₫.

---

## 6. Dữ liệu

### 6.1. Lớp `Transaction` (Requirement mục 1)
| Thuộc tính | Kiểu Java | Ghi chú |
|---|---|---|
| `id` | `long` | Mã giao dịch |
| `description` | `String` | Nội dung |
| `amount` | `long` | Số tiền (VND, số nguyên) |
| `type` | `String` | `"INCOME"` / `"EXPENSE"` (hằng số) |
| `category` | `String` | Mã danh mục, ví dụ `FOOD`, `SALARY` |
| `date` | `String` | `yyyy-MM-dd` |

- Constructor đầy đủ tham số, constructor không có `id` (dùng khi thêm mới), getter/setter cho tất cả thuộc tính.
- Danh sách giao dịch quản lý bằng `ArrayList<Transaction>`.

### 6.2. Bảng SQLite `transactions` (qua `SQLiteOpenHelper`)
```sql
CREATE TABLE transactions (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    description TEXT    NOT NULL,
    amount      INTEGER NOT NULL CHECK (amount > 0),
    type        TEXT    NOT NULL CHECK (type IN ('INCOME','EXPENSE')),
    category    TEXT    NOT NULL,
    date        TEXT    NOT NULL   -- yyyy-MM-dd
);
```
Các hàm DAO cần có: `insert(Transaction)`, `update(Transaction)`, `delete(long id)`, `getById(long id)`, `getAll()` (ORDER BY date DESC, id DESC), `getByType(String type)`. Dùng tham số `?` (không nối chuỗi SQL), bọc `try/catch` và trả kết quả thành công/thất bại.

### 6.3. Danh mục (mã cố định, nhãn lấy từ `strings.xml`)
| Loại | Mã | Nhãn hiển thị |
|---|---|---|
| Thu | SALARY / BONUS / INVESTMENT / OTHER_INCOME | Lương / Thưởng / Đầu tư / Thu nhập khác |
| Chi | FOOD / TRANSPORT / SHOPPING / ENTERTAINMENT / BILLS / HEALTH / EDUCATION / OTHER_EXPENSE | Ăn uống / Di chuyển / Mua sắm / Giải trí / Hóa đơn / Sức khỏe / Học tập / Chi phí khác |

### 6.4. SharedPreferences (file `pocketflow_prefs`)
| Key | Kiểu | Ý nghĩa |
|---|---|---|
| `budget_yyyy-MM` (vd `budget_2026-12`) | long | Ngân sách của tháng đó; không có key = chưa đặt |
| `history_filter` | String | `ALL` / `INCOME` / `EXPENSE`, mặc định `ALL` |

### 6.5. Dữ liệu mẫu
Chuẩn bị ≥ 20 giao dịch trải trên nhiều tháng (có cả ngày 1 và ngày cuối tháng) để demo và kiểm thử (Requirement phần nộp bài A).

---

## 7. Thiết kế màn hình (Requirement mục 3)

### 7.1. Màn hình Tổng quan – `DashboardActivity` (màn hình chính)
| Khu vực | Thành phần |
|---|---|
| Header | Tên app, nhãn "Tháng MM/yyyy" |
| Thẻ Số dư | Số dư lớn; bên dưới 2 ô Tổng thu (xanh) – Tổng chi (đỏ) |
| Thẻ Ngân sách | Ngân sách / Đã chi / Còn lại, `ProgressBar` % đã dùng, nút "Đặt ngân sách" |
| Khoản chi lớn nhất | Nội dung – danh mục – số tiền – ngày, hoặc trạng thái trống |
| Chi theo danh mục | Danh sách danh mục: tên, số tiền, % |
| Giao dịch gần đây | 5 giao dịch mới nhất + nút "Xem tất cả" |
| Hành động | Nút/FAB "Thêm giao dịch" |

### 7.2. Màn hình Thêm/Sửa – `AddEditTransactionActivity`
| Thành phần | Control gợi ý |
|---|---|
| Tiêu đề | "Thêm giao dịch" / "Sửa giao dịch" |
| Loại | `RadioGroup` (Thu / Chi) hoặc toggle |
| Số tiền | `EditText` `inputType="number"` |
| Nội dung | `EditText` |
| Danh mục | `Spinner` (nạp lại khi đổi loại) |
| Ngày | `TextView`/`EditText` không gõ được, chạm mở `DatePickerDialog`, hiển thị `dd/MM/yyyy` |
| Nút | Lưu, Hủy; (chế độ sửa) Xóa |

### 7.3. Màn hình Lịch sử – `TransactionHistoryActivity`
| Thành phần | Control gợi ý |
|---|---|
| Bộ lọc | `RadioGroup`/`ChipGroup`: Tất cả – Thu – Chi |
| Danh sách | `RecyclerView` + `TransactionAdapter` + layout `item_transaction.xml` |
| Trạng thái trống | `TextView` hiển thị khi danh sách rỗng |
| Hành động | Chạm dòng = sửa; Nhấn giữ = xóa; nút Thêm |

### 7.4. Yêu cầu chung giao diện
- Tối thiểu **3 màn hình**, thiết kế XML, dùng **≥ 2 loại Layout** (ví dụ `ConstraintLayout` cho bố cục màn hình, `LinearLayout` cho form/thẻ, `CardView`, `ScrollView`/`NestedScrollView` cho Tổng quan khi xoay ngang).
- Màu: xanh navy đậm (nền/header), xanh emerald (Thu, nút chính), đỏ (Chi, vượt ngân sách), trắng, xám nhạt.
- Dùng đơn vị `dp` cho kích thước, `sp` cho chữ; dùng được ở cả màn hình dọc và ngang.

---

## 8. Điều hướng & truyền dữ liệu (Requirement mục 4)

| Từ → Đến | Cách | Dữ liệu truyền |
|---|---|---|
| Tổng quan → Thêm | `new Intent(this, AddEditTransactionActivity.class)` | – |
| Tổng quan → Lịch sử | Intent | – |
| Lịch sử / Tổng quan → Sửa | Intent + `putExtra("transaction_id", id)` | `long id` |
| Thêm/Sửa → quay lại | `setResult(RESULT_OK)` + `finish()` | Màn hình trước tải lại trong `onResume()` (hoặc `ActivityResultLauncher`) |

- `DatePickerDialog`: mở với ngày đang chọn, `getDatePicker().setMaxDate(System.currentTimeMillis())`.
- Định dạng tiền: `NumberFormat.getCurrencyInstance(new Locale("vi", "VN"))` → `1.500.000 ₫`; đặt trong một lớp tiện ích `CurrencyUtils`.
- Toàn bộ chữ hiển thị nằm trong `strings.xml` (không hard-code trong Java/XML).

---

## 9. Xử lý sự kiện (Requirement mục 5)

| Sự kiện | Listener | Hành vi |
|---|---|---|
| Nhấn Thêm / Lưu / Hủy / Xem tất cả / Đặt ngân sách | `OnClickListener` / `android:onClick` | Theo UC tương ứng |
| Chạm ô Ngày | `OnClickListener` | Mở DatePickerDialog |
| Chọn ngày | `OnDateSetListener` | Cập nhật ngày đã chọn |
| Đổi Loại Thu/Chi | `RadioGroup.OnCheckedChangeListener` | Nạp lại danh mục |
| Chọn bộ lọc | `OnCheckedChangeListener` | Lọc + lưu SharedPreferences |
| Chạm 1 dòng Lịch sử | Callback click trong Adapter | Mở Sửa |
| **Nhấn giữ** 1 dòng (tương tác bổ sung) | `OnLongClickListener` | Hộp thoại xác nhận xóa |
| Xác nhận xóa | `AlertDialog` positive/negative button | Xóa / Hủy |
| (Tùy chọn) Vuốt để xóa | `ItemTouchHelper` | Hộp thoại xác nhận xóa |

---

## 10. Lưu trữ & trạng thái (Requirement mục 6, Activity Lifecycle)

| Tình huống | Cách xử lý |
|---|---|
| Đóng/mở lại app | Giao dịch đọc lại từ SQLite; ngân sách, bộ lọc đọc từ SharedPreferences |
| Xoay màn hình ở Lịch sử | Lưu bộ lọc trong `onSaveInstanceState`, khôi phục trong `onCreate` (đồng thời có bản trong SharedPreferences) |
| Xoay màn hình ở Thêm/Sửa | `EditText` có id tự giữ chữ; **ngày đã chọn, loại, vị trí danh mục** phải lưu vào `onSaveInstanceState` để không bị reset |
| Xoay khi đang mở hộp thoại ngân sách/xóa | Đề xuất dùng `DialogFragment` để hộp thoại không mất, hoặc chấp nhận đóng hộp thoại mà không thay đổi dữ liệu |
| Quay lại Tổng quan/Lịch sử | Tải lại dữ liệu ở `onResume()` |

---

## 11. Danh mục thông báo (strings.xml)

| Tình huống | Nội dung |
|---|---|
| Nội dung trống | "Vui lòng nhập nội dung giao dịch" |
| Số tiền trống | "Vui lòng nhập số tiền" |
| Số tiền không hợp lệ | "Số tiền không hợp lệ" |
| Số tiền ≤ 0 | "Số tiền phải lớn hơn 0" |
| Số tiền quá lớn | "Số tiền vượt quá giới hạn cho phép" |
| Chưa chọn danh mục | "Vui lòng chọn danh mục" |
| Ngày tương lai | "Ngày giao dịch không được ở tương lai" |
| Lưu thành công / thất bại | "Đã lưu giao dịch" / "Không thể lưu giao dịch. Vui lòng thử lại" |
| Xóa | "Bạn có chắc muốn xóa giao dịch này?" – "Đã xóa giao dịch" – "Không thể xóa giao dịch" |
| Ngân sách sai | "Ngân sách phải là số lớn hơn hoặc bằng 0" |
| Ngân sách chưa đặt | "Chưa đặt ngân sách" |
| Vượt ngân sách | "Bạn đã vượt ngân sách tháng này" |
| Danh sách trống | "Chưa có giao dịch nào" / "Không có giao dịch thu" / "Không có giao dịch chi" |
| Không có khoản chi | "Chưa có khoản chi nào trong tháng" |
| Không tìm thấy | "Giao dịch không tồn tại" |

---

## 12. Kiểm thử (yêu cầu "không lỗi khi nhập sai, để trống, thao tác không hợp lệ")

| # | Trường hợp | Dữ liệu | Kết quả mong đợi |
|---|---|---|---|
| TC01 | Thêm thu hợp lệ | "Lương", 3.000.000, Thu, Lương, hôm nay | Lưu, hiện trong Lịch sử, Tổng thu tăng |
| TC02 | Thêm chi hợp lệ | "Ăn trưa", 35.000, Chi, Ăn uống | Lưu, Tổng chi & Còn lại cập nhật |
| TC03 | Để trống nội dung | "" / "   " | Báo lỗi, không lưu |
| TC04 | Để trống số tiền | "" | Báo lỗi, không lưu |
| TC05 | Số tiền = 0 | 0 | "Số tiền phải lớn hơn 0" |
| TC06 | Số tiền âm / chữ / rất lớn | -5000, "abc", 99999999999999999 | Báo lỗi, app không crash |
| TC07 | Ngày tương lai | ngày mai | Không chọn được / báo lỗi |
| TC08 | Sửa giao dịch | đổi số tiền | Cập nhật, số bản ghi không đổi |
| TC09 | Sửa Chi → Thu | đổi loại | Danh mục đổi sang nhóm Thu, không lưu danh mục Chi |
| TC10 | Xóa – Hủy | | Bản ghi còn nguyên |
| TC11 | Xóa – Xác nhận | | Bản ghi mất, tổng cập nhật |
| TC12 | Lọc Thu / Chi / Tất cả | | Chỉ hiện đúng loại |
| TC13 | Xoay màn hình khi đang lọc "Chi" | | Vẫn là "Chi" |
| TC14 | Tắt hẳn app, mở lại | | Giao dịch, ngân sách, bộ lọc còn nguyên |
| TC15 | Xoay màn hình khi đang nhập form | | Dữ liệu đã nhập & ngày đã chọn còn nguyên |
| TC16 | Chưa đặt ngân sách | | Hiện "Chưa đặt ngân sách" |
| TC17 | Ngân sách âm / trống / chữ | | Báo lỗi, không lưu |
| TC18 | Chi vượt ngân sách | NS 100.000, chi 150.000 | Còn lại -50.000 ₫, cảnh báo |
| TC19 | Giao dịch tháng trước | ngày 30/11 | Không tính vào Tổng quan tháng 12, vẫn có trong Lịch sử |
| TC20 | Biên tháng | 01/12 và 31/12 | Đều tính vào tháng 12 |
| TC21 | App chưa có dữ liệu | cài mới | Mọi màn hình hiển thị trạng thái trống, không crash |
| TC22 | Nhấn Lưu liên tục nhiều lần | | Chỉ tạo 1 bản ghi (vô hiệu nút sau lần nhấn đầu) |

---

## 13. Cấu trúc mã nguồn đề xuất (MVC đơn giản)

```
com.example.pocketflow
├── model/        Transaction, TransactionType, Category
├── database/     DatabaseHelper (SQLiteOpenHelper), TransactionDao
├── logic/        FinanceCalculator, TransactionValidator
├── preferences/  AppPreferences (ngân sách, bộ lọc)
├── adapter/      TransactionAdapter, CategorySummaryAdapter
├── util/         CurrencyUtils, DateUtils
└── ui/           DashboardActivity, AddEditTransactionActivity, TransactionHistoryActivity
res/layout:  activity_dashboard.xml, activity_add_edit_transaction.xml,
             activity_transaction_history.xml, item_transaction.xml, item_category_summary.xml,
             dialog_budget.xml
res/values:  strings.xml, colors.xml, dimens.xml, themes.xml
```

---

## 14. Bảng đối chiếu Requirement → Chức năng

| Mục Requirement | Điểm | Đáp ứng bởi |
|---|---|---|
| 1. Lớp Transaction, constructor, getter/setter, ArrayList | 1,5 | §6.1, `TransactionDao.getAll()` trả `ArrayList` |
| 2. Tổng thu, tổng chi, số dư, chi lớn nhất, thống kê danh mục | 1,5 | §5, UC01 |
| 3. 3 màn hình: Tổng quan, Thêm, Lịch sử | 1,5 | §7 |
| 4. Intent, DatePickerDialog, String Resources, định dạng tiền | 1,5 | §8, BR-05, BR-16 |
| 5. Thêm/sửa/xóa, lọc thu/chi, số tiền > 0 | 1,5 | UC02–UC06, BR-02, §9 |
| 6. SQLite, SharedPreferences ngân sách, giữ bộ lọc | 1,5 | §6.2, §6.4, §10 |
| 7. Demo & báo cáo | 1 | §15 |
| Yêu cầu chung: Java, ≥3 màn hình XML, ≥2 Layout, listener + tương tác bổ sung, Intent truyền dữ liệu, lưu trữ, lifecycle, tài nguyên, AI, kiểm thử | – | §6, §7.4, §8, §9, §10, §11, §12, §15 |

---

## 15. Sản phẩm cần nộp (ngoài app)

1. **Source code**: toàn bộ project Android Studio, code Java/XML, tài nguyên, dữ liệu mẫu (§6.5).
2. **Báo cáo** gồm: giới thiệu bài toán & mục tiêu (§1) · phân tích yêu cầu chức năng (§2–§4) · thiết kế màn hình (§7, kèm ảnh chụp) · thiết kế class & cấu trúc dữ liệu (§6, §13) · chức năng đã hoàn thành · test case & kết quả (§12) · vấn đề còn tồn tại · phân công thành viên · công cụ AI đã dùng & cách kiểm chứng.
3. **Slide**: giới thiệu bài toán · kiến trúc (MVC, sơ đồ điều hướng) · chức năng chính · demo & kết quả · phân công.
4. **Nhật ký AI**: ghi lại công cụ, prompt/nội dung đã nhờ AI, phần code AI sinh ra, cách nhóm kiểm tra (chạy test case §12, đối chiếu số liệu tính tay ở §5).

**Kịch bản demo gợi ý:** mở app trống → đặt ngân sách 2.000.000 ₫ → thêm 1 khoản thu + 3–4 khoản chi → xem Tổng quan (tổng, số dư, chi lớn nhất, danh mục) → thử nhập sai (để trống, số 0, ngày tương lai) → sửa 1 giao dịch → xóa 1 giao dịch (thử Hủy trước) → lọc Chi, xoay màn hình → tắt app mở lại chứng minh dữ liệu còn.
