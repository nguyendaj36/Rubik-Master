# Rubik Master

**Rubik Master** là ứng dụng Android viết bằng **Kotlin** và **Jetpack Compose (Material Design 3)** giúp nhận diện, kiểm tra tính hợp lệ, giải từng bước trực quan 3D, luyện tập tốc độ chuẩn WCA và học công thức nhiều loại khối Rubik.

---

## Tính năng chính

### 1. Quét Camera & Nhập màu 2D/3D
- **Quét bằng Camera (CameraX):** Hỗ trợ nhận diện màu từng mặt theo thời gian thực qua `CubeColorAnalyzer` cho Rubik 2×2, 3×3, 4×4 và 5×5, kèm cho phép chỉnh sửa thủ công từng ô nếu ánh sáng lệch màu.
- **Chọn ảnh từ thư viện:** Tích hợp Android Photo Picker (`PickVisualMedia`) không cần cấp quyền đọc bộ nhớ rộng.
- **Nhập thủ công 2D/3D:** Tô màu trực tiếp trên lưới trải phẳng hoặc chạm trên mô hình 3D tương tác.
- **Kiểm tra hợp lệ toán học (`CubeValidator`):** Kiểm tra số lượng màu, cấu trúc viên góc/cạnh/tâm, định hướng và tính chẵn lẻ (parity) trước khi giải — không đưa ra lời giải sai cho trạng thái vật lý bất khả thi.

### 2. Bộ giải đa thuật toán & Mô phỏng 3D từng bước
- **3 chế độ giải:**
  - **Tối ưu số bước:** Tìm chuỗi xoay ngắn nhất trong phạm vi thuật toán.
  - **Giải nhanh:** Ưu tiên tốc độ xử lý tức thì trên thiết bị di động.
  - **Dễ thực hiện:** Chia theo từng giai đoạn rõ ràng kèm giải thích chi tiết (phù hợp người mới).
- **Minh bạch hệ quy chiếu đếm bước:** Hỗ trợ chuyển đổi giữa **HTM** (*Half Turn Metric*), **QTM** (*Quarter Turn Metric*) và **STM** (*Slice Turn Metric*).
- **Trình xem 3D tương tác (`Cube3DView`):** Phát/tạm dừng từng bước, điều chỉnh tốc độ hoạt ảnh, xoay tự do góc nhìn 3D và **tính năng xử lý xoay nhầm** (tính lại lộ trình tiếp nối khi người dùng lỡ xoay sai).

### 3. Danh mục khối Rubik (`PuzzleCatalog`)
| Phân loại | Khối hỗ trợ | Trạng thái trong ứng dụng |
| :--- | :--- | :--- |
| **Lập phương chuẩn** | Rubik 2×2, 3×3, 4×4, 5×5 | **Hỗ trợ đầy đủ** (Camera, Nhập 2D/3D, Kiểm tra, Bộ giải & 3D) |
| **Khối đa diện** | Pyraminx, Skewb | **Hỗ trợ đầy đủ** (Nhập thủ công, Kiểm tra, Bộ giải tối ưu & 3D) |
| **Kích thước lớn & Thử nghiệm** | Rubik 6×6 – 10×10, Megaminx | **Thử nghiệm** (Scramble chuẩn WCA, Mô hình 3D / Đồng hồ luyện tập) |
| **Biến thể hình học** | Square-1, Mirror, Fisher, Windmill, Ivy, Redi, Dino, Gear, Ghost, Helicopter | **Danh mục thông tin** (Cấu trúc hình học, ký hiệu & trạng thái hỗ trợ) |

> **Thuật toán nội bộ trên thiết bị:**
> - **2×2:** Tìm kiếm hai chiều tối ưu (≤11 HTM).
> - **3×3:** Kociemba Two-Phase (≤22 HTM) và Layer-by-Layer 7 bước cho người mới.
> - **4×4 & 5×5:** Phương pháp Rút gọn (*Reduction*: Tâm → Ghép cạnh → Giải 3×3) kèm tự động xử lý OLL/PLL Parity.
> - **Pyraminx & Skewb:** Tìm kiếm không gian trạng thái tối ưu (≤11 bước).

### 4. Thử thách, Đồng hồ Speedcubing & Học viện
- **Thử thách ngẫu nhiên (`ChallengeScreen`):** Tạo scramble hợp lệ với nhiều chế độ, cấp độ khó và gợi ý theo tầng.
- **Đồng hồ chuẩn WCA (`TimerStatsScreen`):** Đếm ngược quan sát (0s / 8s / 15s), đánh dấu `+2` / `DNF`, lưu lịch sử lượt giải, tính **PB**, **Ao5**, **Ao12** và vẽ biểu đồ tiến bộ.
- **Học viện Rubik (`AcademyScreen`):** Lộ trình bài học kèm câu hỏi trắc nghiệm cùng thư viện công thức **Beginner, CFOP, Roux, Parity**.

### 5. Dùng ngoại tuyến (Guest Mode) hoặc Đồng bộ Đám mây
- **Chế độ Khách (Không cần đăng nhập):** Sử dụng toàn bộ bộ giải, đồng hồ, học viện và lưu lịch sử/cài đặt ngay trên máy qua **Jetpack DataStore Preferences**.
- **Đồng bộ Google & Cloud Firestore:** Người dùng có thể đăng nhập bằng Google thông qua **Jetpack Credential Manager** + **Firebase Auth** để đồng bộ dữ liệu lên **Cloud Firestore** (được bảo vệ theo từng UID trong `firestore.rules`).
- **Sao lưu & Khôi phục JSON:** Hỗ trợ xuất và nhập lại dữ liệu lịch sử/lượt giải dưới dạng JSON.

### 6. Cài đặt, Giao diện & Song ngữ
- **Thông tin tài khoản:** Xem trạng thái Khách hoặc tài khoản Google, chuyển đổi/đăng xuất linh hoạt.
- **Tùy chỉnh giao diện (`Theme.kt`):**
  - Chế độ hiển thị: **Tối (Dark)**, **Sáng (Light)** hoặc **Theo hệ thống**.
  - 5 tông màu chủ đạo (*Accent*): **Cyan Điện Tử**, **Xanh Cobalt**, **Xanh Ngọc**, **Vàng Hổ Phách**, **Tím Neon**.
  - 3 bảng màu sticker cho mô hình Rubik 3D.
- **Đa ngôn ngữ (`AppStrings.kt`):** Chuyển đổi tức thì giữa **Tiếng Việt** và **English**.
- **Giao diện thích ứng (Adaptive UI):** Tự động chuyển giữa `NavigationBar` (màn hình hẹp) và `NavigationRail` (máy tính bảng / màn hình rộng ≥ 600dp).

---

## Công nghệ sử dụng

- **Ngôn ngữ & Nền tảng:** Kotlin `2.2.10`, Android Gradle Plugin `9.1.1`, `minSdk 24`, `targetSdk 36`, `compileSdk 36`, Java `11`.
- **Giao diện:** Jetpack Compose (BOM `2024.09.00`), Material Design 3, Material Icons Extended, Navigation Compose `2.8.9`.
- **Camera:** AndroidX CameraX `1.5.0` (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`).
- **Lưu trữ & Xác thực:**
  - Jetpack DataStore Preferences `1.1.7`
  - Firebase BOM `34.17.0` (`firebase-auth`, `firebase-firestore`)
  - Jetpack Credential Manager `1.5.0` & Google Identity (`googleid` `1.1.1`)
- **Kiểm thử:** JUnit `4.13.2`, Robolectric `4.16.1`, Kotlinx Coroutines Test `1.10.2`.

---

## Cấu trúc dự án

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt                  # Entry point, điều hướng & shell thích ứng
│       │   │   ├── camera/
│       │   │   │   └── CubeColorAnalyzer.kt         # Phân tích màu từ CameraX / ảnh
│       │   │   ├── data/
│       │   │   │   ├── auth/                        # Google Credential Manager & Firebase Auth
│       │   │   │   ├── local/                       # DataStore (Guest mode, cấu hình, JSON backup)
│       │   │   │   ├── model/                       # DTO đồng bộ dữ liệu
│       │   │   │   ├── remote/                      # Tương tác Cloud Firestore
│       │   │   │   └── repository/                  # Repository hợp nhất Local & Cloud
│       │   │   ├── domain/
│       │   │   │   ├── academy/                     # Giáo trình & thư viện công thức
│       │   │   │   ├── model/                       # CubeColor, CubeState, Move, Polyhedra, Catalog
│       │   │   │   ├── solver/                      # 2x2, 3x3 (Kociemba/LBL), NxN, Pyraminx, Skewb
│       │   │   │   └── validation/                  # Bộ kiểm tra hợp lệ trạng thái
│       │   │   └── ui/
│       │   │       ├── i18n/                        # Chuỗi song ngữ VI / EN
│       │   │       ├── screens/                     # 10 màn hình Compose chính
│       │   │       ├── theme/                       # Theme, Typography, Color & 5 Accent presets
│       │   │       ├── viewer3d/                    # Trình render & mô phỏng 3D tương tác
│       │   │       └── viewmodel/                   # RubikMainViewModel (StateFlow)
│       │   └── res/                                 # Drawables, mipmap icon, strings, themes
│       └── test/java/com/example/                   # Unit tests, Solver tests, Robolectric & Rules tests
├── gradle/libs.versions.toml                        # Version Catalog quản lý thư viện
├── firebase-blueprint.json                          # Lược đồ dữ liệu Firestore
├── firestore.rules                                  # Luật bảo mật Cloud Firestore
├── firestore.test.js                                # Kiểm thử quy tắc Firestore
├── firebase.json                                    # Cấu hình Firebase Emulator/Rules
├── metadata.json                                    # Metadata ứng dụng trên nền tảng
└── settings.gradle.kts
```

---

## Xây dựng & Kiểm thử

### Lưu ý cấu hình
- Nếu cần cấu hình biến môi trường hoặc khóa bí mật bổ sung, tham khảo `.env.example` (không tạo file `local.properties` thủ công nếu dùng biến môi trường container `ANDROID_SDK_ROOT`).
- Kết nối Firebase Firestore/Auth sử dụng cấu hình `google-services` và `firestore.rules`; người dùng không muốn kết nối đám mây vẫn có thể sử dụng đầy đủ ở **Chế độ Khách**.

### Lệnh kiểm thử & biên dịch
Chạy toàn bộ Unit Test và Robolectric Test trên JVM:

```bash
gradle :app:testDebugUnitTest
```

Biên dịch gói APK Debug:

```bash
gradle :app:assembleDebug
```
