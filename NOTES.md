# Home Rental App — Ghi chú phát triển

Cập nhật: 23/10/2026

## Cấu trúc code (sau khi chia thư mục)

```
app/src/main/java/com/example/fyp/
├── auth/      Login, SignUp, Role
├── owner/     OwnerHomeScreen, CreateRoom, RoomDetail, OwnerNotify, OwnerBilling,
│              OwnerElectricWater, OwnerProfile, ReportedIssue, TenantForms
├── tenant/    TenantHomeScreen, TenantRequest, TenantBilling, TenantElectricWater,
│              TenantProfile, RegForm, ReportIssue
├── chat/      ChatScreen, OwnerChat
├── common/    AccountDetail, Camera
├── model/     Room, Tenant, TenantForm, NotifyItem, Messages
└── adapter/   RoomAdapter, TenantAdapter, NotifyAdapter, ReportsAdapter,
               TenantFormAdapter, ChatRoomAdapter, MessageAdapter
```

- Thư mục `res/layout` giữ phẳng vì Android không hỗ trợ thư mục con cho layout. Tên file theo tiền tố: `activity_*`, `item_*`, `room_card`.
- `AndroidManifest.xml` đã trỏ activity theo package mới (ví dụ `.auth.Login`). `ChatScreen` thêm `adjustResize` để bàn phím không che ô nhập.

## Giao diện SafeTro (thiết kế lại 23/10/2026)

Mục tiêu: tối giản, chữ lớn, dễ dùng cho người lớn tuổi, ít icon.

| Thành phần | Quy ước |
|---|---|
| Nền / chữ | Nền trắng, ô nhập nền xám nhạt `#F2F6F6` viền mảnh, chữ mực `#14232B`, chữ phụ `#46545C` |
| Màu hành động | Xanh ngọc `#0A6C74` (nút chính, liên kết, Back) |
| Điểm nhấn duy nhất | Số phòng hiện như biển số nhà: nền vàng nghệ `#F2B632`, viền mực |
| Hình khối | Nút bo tròn hết cỡ, thẻ bo 20dp, ô nhập bo 16dp, chip dạng viên thuốc (cảm hứng từ một UI kit bất động sản, đã đổi màu) |
| Trạng thái | Chip có chữ ("Available", "Full"), không chỉ dùng màu |
| Cỡ chữ | Tiêu đề 28sp, thân 18sp, nhãn 16sp; vùng chạm tối thiểu 48–56dp |
| Form | Nhãn luôn hiện phía trên ô nhập, không dùng hint thay nhãn |
| Điều hướng | "Back" là chữ ở góc trên trái mọi màn hình; thanh dưới luôn hiện nhãn |
| Icon | Chỉ còn mũi tên của ô chọn và icon thanh điều hướng dưới |
| Chế độ tối | Tắt (chỉ giao diện sáng để giữ độ tương phản) |

Style dùng chung nằm trong `res/values/styles.xml` (`App.Title`, `App.Input`, `App.Button`, `App.Card`, `App.Plate`, `App.Chip`...). Màu nằm trong `res/values/colors.xml`.

Thay đổi Kotlin đi kèm giao diện mới: nút Google ở `Login`/`SignUp` giờ là cả hàng bấm được; `addRoomBtn` là nút "Add a room" thay vì FAB; nút gửi chat là nút "Send"; `ReportedIssue` dùng đúng layout `activity_reported_issue`.

**Chưa làm:** toàn bộ chữ trên giao diện vẫn là tiếng Anh (khớp với thông báo toast trong code). Muốn người lớn tuổi Việt Nam dùng thoải mái thì nên chuyển sang tiếng Việt qua `strings.xml` (`values-vi`).

## Luồng app hiện tại

**Đăng nhập** — `Login` → `checkUserRole()`:
- chưa có `users/{uid}` hoặc thiếu `role` → `Role` (chọn Tenant/Owner)
- `owner` → `OwnerHomeScreen`
- `tenant` có `roomId` → `TenantHomeScreen`, chưa có → `TenantRequest`

**Người thuê:** `TenantRequest` (gửi Room ID) → chờ chủ trọ duyệt → `TenantHomeScreen`
- Đăng ký tạm trú (`RegForm`), Báo sự cố (`ReportIssue`), SOS gọi chủ trọ
- Bottom nav: Chat, Điện nước (`TenantElectricWater`), Hoá đơn (`TenantBilling`), Hồ sơ

**Chủ trọ:** `OwnerHomeScreen` (danh sách phòng)
- Tạo/sửa/xoá phòng, kick người thuê (`CreateRoom`, `RoomDetail`)
- Duyệt yêu cầu vào phòng (`OwnerNotify`), duyệt sự cố (`ReportedIssue`)
- Chụp công tơ điện nước (`OwnerElectricWater` → `bills`), lập hoá đơn (`OwnerBilling` → `bills_final`)
- Hồ sơ, xuất phiếu tạm trú (`TenantForms`)

**Firestore:** `users`, `rooms`, `room_requests`, `tenant_forms`, `tenant_reports`, `bills`, `bills_final`, `messages/{roomId}/chat`

## Đã sửa (23/10/2026)

- [x] Bỏ lưu mật khẩu plaintext vào Firestore (`Role`, `SignUp`)
- [x] Đăng ký Google bằng tài khoản đã có không còn bị reset role/phòng (`SignUp`)
- [x] Bỏ phụ thuộc collection `contracts` (không ai ghi), định tuyến người thuê theo `users.roomId` (`Login`)
- [x] Chủ trọ chỉ thấy báo cáo sự cố của phòng mình; báo cáo lưu `roomId` thật (`ReportedIssue`, `ReportIssue`)
- [x] Một người thuê chỉ thuộc một phòng (`OwnerNotify`, `TenantRequest`)
- [x] Request bị từ chối có thể gửi lại (`TenantRequest`)
- [x] Đổi mật khẩu/email: hỏi mật khẩu hiện tại để reauth (`AccountDetail`)
- [x] Xoá phòng dọn luôn request/bills/reports và giải phóng người thuê (`RoomDetail`)
- [x] Người thuê xoá tài khoản thì trả lại chỗ trong phòng (`TenantProfile`)
- [x] Chủ trọ xoá tài khoản thì reset `roomId` của người thuê (`OwnerProfile`)
- [x] `maxPeople` không được nhỏ hơn số người hiện tại; danh sách người thuê hiển thị đúng; `currentPeople` không âm (`RoomDetail`)
- [x] Tên phòng trong hoá đơn lấy từ `rooms` (`TenantBilling`)
- [x] Không gửi form tạm trú khi chưa tải xong phòng (`RegForm`)

## Việc cần làm ngay

- [ ] Build trong Android Studio và test lại: đăng ký, duyệt vào phòng, báo sự cố, đổi mật khẩu, xoá phòng, xoá tài khoản
- [ ] Xoá field `password` còn sót trong các document `users` cũ (Firestore Console)
- [x] Firestore Security Rules: `firestore.rules` (chưa deploy — `firebase deploy --only firestore:rules` hoặc dán vào Console)
  - Yêu cầu vào phòng có id `<roomId>_<tenantId>`; yêu cầu tạo bằng bản app cũ phải gửi lại.
  - Thông báo chung lưu 1 document cho mỗi phòng (trường `roomId`).
  - `currentPeople` luôn bằng số phần tử `tenants`.
  - Test rules: `cd rules-test && npm install && npm test` (cần JDK 21+; chạy emulator, 25 test luồng app + tấn công).
- [ ] Tạo composite index cho `bills` và `bills_final` (`roomId` + `timestamp` desc) — thiếu thì query hoá đơn lỗi im lặng

## Lỗi còn tồn tại

- [ ] `OwnerBilling` nhân thẳng chỉ số công tơ với đơn giá — nếu là chỉ số cộng dồn thì phải trừ chỉ số tháng trước
- [ ] Một tháng có nhiều bản ghi `bills` thì bị trùng trong spinner; gửi lại hoá đơn tạo bản ghi mới thay vì cập nhật
- [ ] Xoá phòng chưa xoá tin nhắn trong `messages/{roomId}/chat`
- [ ] Xoá tài khoản người thuê: nếu Firebase yêu cầu đăng nhập lại thì dữ liệu đã bị dọn nhưng tài khoản Auth vẫn còn
- [ ] Callback `onChatClick` trong `OwnerChat` là code chết
- [ ] Màn `Camera` (RTSP, IP hardcode `192.168.17.1`) không vào được từ đâu
- [ ] Ảnh lưu base64 trong Firestore (giới hạn 1 MB/doc) — nên chuyển sang Firebase Storage

## So với ý tưởng ban đầu — còn thiếu

| Chức năng | Hình khối | Nút bo tròn hết cỡ, thẻ bo 20dp, ô nhập bo 16dp, chip dạng viên thuốc (cảm hứng từ một UI kit bất động sản, đã đổi màu) |
| Trạng thái |
|---|---|
| Quản lý nhiều dãy trọ | Một phần — chưa có khái niệm dãy/toà để nhóm phòng |
| Thanh toán online (VietQR, Momo, ZaloPay) | Chưa có |
| Xuất hoá đơn ra Excel | Chưa có (thư viện Apache POI đã khai báo nhưng chưa dùng) |
| Thông báo nhắc nợ, nhắc hạn đóng tiền | Chưa có (chưa có Firebase Cloud Messaging) |
| Firebase Storage | Chưa dùng |

## Lộ trình đề xuất

1. Thêm trạng thái hoá đơn: `status` (`unpaid`/`paid`) và `dueDate` trong `bills_final` — nền cho cả 3 tính năng còn thiếu
2. QR VietQR qua `img.vietqr.io` (số tài khoản chủ trọ + số tiền + nội dung "mã phòng + tháng"); chủ trọ bấm "Đã nhận tiền" để xác nhận. Momo/ZaloPay cần đăng ký merchant, làm sau
3. Xuất Excel bằng Apache POI → `.xlsx` vào Downloads, chia sẻ qua share intent
4. Nhắc nợ: FCM; gửi theo lịch cần Cloud Functions (gói Blaze), phương án nhẹ hơn là kiểm tra hoá đơn quá hạn khi mở app hoặc dùng WorkManager

## Xem trước giao diện
- `app/src/main/java/com/example/fyp/preview/Previews.kt`: mở trong Android Studio (Split/Design) để xem mọi màn với dữ liệu mẫu (`app/SampleData.kt`), không cần Firebase.
- Bản debug mở thẳng một màn trên máy ảo: `adb shell am start -n com.example.fyp/.MainActivity --es sample owner --es route o/revenue` (`sample` = `owner` | `tenant`, `route` theo `Routes`).
