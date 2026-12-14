# MoneyMate - Ứng dụng Quản lý Tài chính Cá nhân (Nhóm 14)

## 1. Giới thiệu
Ứng dụng Android quản lý thu chi, ngân sách tháng, thống kê biểu đồ,
thú cưng đồng hành Pet "Miu", mục tiêu tiết kiệm Tree Saves,
và sao lưu/phục hồi dữ liệu JSON.

## 2. Tính năng chính
- Quản lý thu/chi theo danh mục
- Thiết lập ngân sách tháng
- Thống kê bằng biểu đồ (MPAndroidChart)
- Pet Miu & Tree Saves
- Sao lưu / phục hồi JSON
- Tài khoản Demo để dùng thử nhanh

## 3. Công nghệ & Kiến trúc
- Kotlin, MVVM + Repository, Single Activity + Fragments
- Room (SQLite), DataStore Preferences
- Navigation Component, ViewBinding, Coroutines/Flow, WorkManager, Gson

## 4. Cơ sở dữ liệu
Dùng SQLite nhúng qua Room (`MoneyMateDatabase`), tự khởi tạo và nạp
danh mục mặc định ở lần chạy đầu. Không cần cài SQL Server.

## 5. Yêu cầu môi trường
- Android Studio bản mới (hỗ trợ AGP/Gradle của dự án)
- JDK 17+
- compileSdk 36, targetSdk 36, minSdk 26 (Android 8.0+)

## 6. Cài đặt & chạy
1. Mở **Android Studio** (khuyến nghị phiên bản Koala / Ladybug trở lên).
2. Chọn **File > Open** và trỏ tới thư mục `MONEY MATE_NHOM14`.
3. Chờ Gradle đồng bộ (Sync Project with Gradle Files) hoàn tất.
4. Chọn thiết bị ảo (Emulator) hoặc điện thoại Android thật (bật USB Debugging) và nhấn **Run (Shift + F10)**.
5. Có thể sử dụng chức năng **Tài khoản Demo** trên màn hình đăng nhập để trải nghiệm nhanh dữ liệu mẫu.