# Đề tài 2 · Personal Expense Tracker

Sinh viên thường gặp khó khăn trong việc kiểm soát chi tiêu hằng ngày. Ứng dụng giúp ghi chép khoản thu, khoản chi và theo dõi ngân sách.

## Yêu cầu thực hiện

### 1. Xây dựng lớp `Transaction` (1,5 điểm)

- Thuộc tính: mã giao dịch, nội dung, số tiền, loại giao dịch, ngày.
- Xây dựng constructor và getter/setter.
- Sử dụng `ArrayList` quản lý các giao dịch.

### 2. Xử lý tính toán (1,5 điểm)

- Tính tổng thu nhập.
- Tính tổng chi tiêu.
- Tính số dư còn lại.
- Xác định khoản chi lớn nhất.
- Thống kê chi tiêu theo danh mục.

### 3. Thiết kế giao diện (1,5 điểm)

- Màn hình tổng quan tài chính.
- Màn hình thêm giao dịch.
- Màn hình lịch sử giao dịch.

### 4. Điều hướng và tài nguyên (1,5 điểm)

- Sử dụng `Intent` chuyển màn hình.
- Sử dụng `DatePickerDialog` để chọn ngày giao dịch.
- Sử dụng String Resources và định dạng tiền tệ.

### 5. Xử lý sự kiện (1,5 điểm)

- Thêm, sửa, xóa giao dịch.
- Lọc giao dịch theo loại thu hoặc chi.
- Kiểm tra số tiền nhập phải lớn hơn 0.

### 6. Lưu trữ và trạng thái (1,5 điểm)

- Lưu giao dịch bằng SQLite.
- `SharedPreferences` lưu ngân sách tháng.
- Duy trì bộ lọc đang chọn khi `Activity` được tạo lại.

### 7. Demo và báo cáo (1 điểm)

- Demo quy trình nhập thu chi và tính số dư.
- Giải thích thuật toán thống kê và lưu trữ dữ liệu.
- Báo cáo cách kiểm thử và sử dụng AI.

## Yêu cầu chung cho tất cả các nhóm

Mỗi nhóm thực hiện một ứng dụng có các yêu cầu sau.

- **Ngôn ngữ Java:** Có class đối tượng, constructor, xử lý chuỗi, điều kiện, vòng lặp, mảng hoặc `ArrayList`.
- **Giao diện Android:** Tối thiểu 3 màn hình, thiết kế bằng XML và vận dụng ít nhất 2 loại Layout phù hợp.
- **Xử lý sự kiện:** Sử dụng Event Listener, `onClick` và ít nhất một hình thức tương tác bổ sung.
- **Điều hướng:** Sử dụng `Intent` để mở `Activity`, truyền dữ liệu.
- **Dữ liệu:** Có khả năng lưu và đọc dữ liệu sau khi đóng, mở ứng dụng bằng `SharedPreferences` hoặc SQLite.
- **Activity Lifecycle:** Xử lý trạng thái khi xoay màn hình hoặc `Activity` được tạo lại.
- **Tài nguyên:** Sử dụng `strings.xml`, `colors.xml`, `dp`, `sp` và các tài nguyên cần thiết.
- **AI:** Sử dụng một công cụ AI hỗ trợ lập trình, ghi lại nội dung đã sử dụng và cách nhóm kiểm tra kết quả.
- **Kiểm thử:** Không bị lỗi khi nhập dữ liệu sai, để trống hoặc thực hiện thao tác không hợp lệ.

## Quy định nộp bài và thuyết trình

### Sản phẩm nhóm phải nộp

#### A. Source code Android

- Toàn bộ project Android Studio.
- Code Java và XML.
- Các tài nguyên cần thiết.
- Database hoặc dữ liệu mẫu phục vụ kiểm thử.

#### B. Báo cáo bài tập lớn

Báo cáo ngắn gọn, có các nội dung sau.

- Giới thiệu bài toán và mục tiêu.
- Phân tích yêu cầu chức năng.
- Thiết kế các màn hình.
- Thiết kế class và cấu trúc dữ liệu.
- Trình bày các chức năng đã hoàn thành.
- Các trường hợp kiểm thử và kết quả.
- Những vấn đề còn tồn tại.
- Phân công nhiệm vụ từng thành viên.
- Công cụ AI đã sử dụng và cách kiểm chứng.

#### C. Slide thuyết trình

- Giới thiệu bài toán.
- Kiến trúc ứng dụng.
- Các chức năng chính.
- Demo và kết quả.
- Phân công nhóm.
