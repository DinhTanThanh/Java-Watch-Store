# HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY WEBSITE CHO NGƯỜI MỚI BẮT ĐẦU

Tài liệu này được thiết kế từng bước một, cực kỳ đơn giản để bạn có thể tự mình chạy được website bán đồng hồ (Java Spring Boot) trên máy tính mà không cần có kiến thức lập trình.

---

## BƯỚC 1: TẢI VÀ CÀI ĐẶT CÁC PHẦN MỀM CẦN THIẾT

Bạn cần cài đặt 3 phần mềm cơ bản sau:

### 1. Laragon (Phần mềm để chạy hệ quản trị cơ sở dữ liệu)
- **Tải về:** Lên Google tìm kiếm từ khóa "Download Laragon" hoặc vào thẳng trang web `https://laragon.org/download/`. Tải phiên bản Laragon Full.
- **Cài đặt:** Mở file cài đặt vừa tải về, nhấn `Next` liên tục cho đến khi quá trình cài đặt hoàn tất.

### 2. Java JDK 21 (Môi trường để chạy code)
- **JDK là gì?:** JDK (Java Development Kit) là một bộ công cụ bắt buộc phải có để máy tính của bạn có thể hiểu và chạy được mã nguồn viết bằng ngôn ngữ Java. Hãy tưởng tượng mã nguồn website là một "kịch bản", thì JDK chính là "đạo diễn và diễn viên" để diễn kịch bản đó lên màn hình cho bạn xem.
- **Tải về:** Lên Google tìm kiếm "Download Java JDK 21". Bạn tải từ trang web của Oracle (chọn bản x64 Installer đuôi `.exe`).
- **Cài đặt:** Mở file cài đặt và cứ nhấn `Next` cho đến khi kết thúc.

### 3. IntelliJ IDEA Community Edition (Phần mềm để mở code)
- **Tải về:** Lên Google gõ "Download IntelliJ IDEA Community". Lưu ý chọn tải phiên bản **Community Edition** vì đây là bản hoàn toàn miễn phí.
- **Cài đặt:** Mở file cài đặt, nhấn `Next` liên tục theo các tùy chọn mặc định để cài.

---

## BƯỚC 2: TẠO CƠ SỞ DỮ LIỆU BẰNG LARAGON

Đây là kho lưu trữ của trang web (lưu tài khoản, sản phẩm, thông tin đơn hàng...). Web của chúng ta dùng MySQL để lưu trữ dữ liệu.

1. Mở phần mềm **Laragon** lên.
2. Bấm vào nút **Start All** (Khởi động tất cả). Khi nào bạn thấy dòng chữ MySQL hiện cổng `3306` là đã chạy thành công.
3. Bấm vào nút **Database** trên giao diện Laragon. 
4. Một phần mềm quản lý (thường là HeidiSQL) sẽ hiện ra. Một bảng thông báo yêu cầu kết nối hiện lên, bạn chỉ cần để mặc định (User: root, Password bỏ trống) và bấm **Open** (Mở).
5. Ở cột menu bên trái, **nhấp chuột phải** vào dòng chữ `Unamed` (hoặc tên máy chủ kết nối) -> Chọn **Create new** (Tạo mới) -> Chọn **Database** (Cơ sở dữ liệu).
6. Ở ô "Tên cơ sở dữ liệu" (Name), bạn hãy gõ chính xác cụm từ sau (viết liền không dấu, chữ thường): `watchsql`
7. Cột Collation chọn `utf8mb4_general_ci` (nếu có yêu cầu), sau đó nhấn **OK**.
*(Lưu ý: Bạn chỉ cần tạo tên như vậy là xong, không cần tạo thêm bất cứ bảng nào bên trong vì mã nguồn website sẽ tự động làm phần việc còn lại).*

---

## BƯỚC 3: MỞ MÃ NGUỒN (CODE) BẰNG INTELLIJ IDEA

1. Đảm bảo rằng bạn đã giải nén thư mục code website ra một thư mục bình thường (chẳng hạn lưu ở thư mục `D:\Java_Watch\demo`).
2. Mở phần mềm **IntelliJ IDEA** lên.
3. Ở cửa sổ màn hình chào mừng, chọn nút **Open**.
4. Chọn đường dẫn tìm đến đúng thư mục code của bạn (thư mục có chứa thư mục con tên là `src` và file `pom.xml`), rồi nhấn nút **OK**.
5. **ĐIỀU RẤT QUAN TRỌNG:** Khi dự án vừa được mở lên, ở góc dưới cùng bên phải màn hình sẽ có một thanh tiến trình màu xanh chạy tải dữ liệu (tải các thư viện). Bạn **bắt buộc phải đợi** cho thanh tải này chạy xong và biến mất hoàn toàn (có thể mất 2-5 phút tùy tốc độ mạng).

---

## BƯỚC 4: CHẠY TRANG WEB

1. Sau khi IntelliJ đã tải xong mọi thứ, nhìn sang cột bên trái màn hình, bạn sẽ thấy cấu trúc thư mục. Hãy bấm để mở lần lượt theo đường dẫn sau:
   `src` -> `main` -> `java` -> `com` -> `example` -> `demo`
2. Bên trong đó, bạn sẽ thấy một file tên là **`DemoApplication`** (hoặc `DemoApplication.java`). File này thường có biểu tượng hình nút Play màu xanh nhỏ.
3. Nhấn **chuột phải** vào file `DemoApplication` này, chọn dòng có chữ **Run 'DemoApplication.main()'** (có kèm biểu tượng tam giác màu xanh lá cây).
4. Nhìn xuống khu vực bảng đen ở dưới đáy màn hình, bạn sẽ thấy vô số dòng chữ chạy liên tục. Đừng lo lắng! Hãy chờ đến khi dòng chữ ngừng chạy, và dòng cuối cùng có nội dung tương tự thế này: 
   `Started DemoApplication in ... seconds (JVM running for ...)`
   => **Xin chúc mừng, website đã được khởi động thành công!**

---

## BƯỚC 5: TRẢI NGHIỆM TRANG WEB

1. Đừng tắt phần mềm IntelliJ và Laragon (bạn chỉ nên thu nhỏ chúng xuống thanh Taskbar).
2. Mở trình duyệt web lên (như Chrome, Cốc Cốc, Safari...).
3. Gõ vào thanh địa chỉ dòng sau: `http://localhost:8080`
4. Trang web bán đồng hồ Luxury của bạn sẽ hiện ra ngay lập tức. 

**Ghi chú dành cho những lần mở máy sau:**
Bất cứ khi nào bạn tắt máy tính và bật lại vào hôm sau, bạn không cần phải cài đặt lại phần mềm nữa, mà chỉ cần làm 2 việc:
1. Mở Laragon lên và nhấn **Start All** (Làm lại **Bước 2.1 và 2.2**)
2. Mở IntelliJ lên, bấm nút Play màu xanh góc trên bên phải màn hình hoặc làm lại **Bước 4** để chạy server.
