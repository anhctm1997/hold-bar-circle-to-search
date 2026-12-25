# Giữ thanh ngang để mở Circle to Search

App Android nhỏ, không có biểu tượng: giữ thanh ngang dưới đáy màn hình nửa giây để mở **Circle to Search chính chủ của Google**. Một quầng sáng dọc cạnh dưới cho biết thao tác giữ đã được bao nhiêu.

App dành cho máy không có sẵn thao tác này, ví dụ vivo bản nội địa Trung Quốc. App **không dùng Trợ năng, không cần root, không có quyền Internet**.

[English](README.md)

**Mới chỉ thử trên vivo X200 Pro mini, OriginOS 7, Android 17.** Máy khác có thể phải chỉnh lại.

## Điều kiện chạy

- Android 13 trở lên.
- Có app Google, và Google có hỗ trợ Circle to Search cho máy đó.
- App Google là trợ lý mặc định.
- Máy tính có adb để thiết lập một lần. Sau đó không cần cáp hay Gỡ lỗi USB.
- Để build: JDK, Python 3, Android SDK ở `~/Android/Sdk` với build-tools 36.1.0 và platform android-36.

## Build và cài đặt

Tải APK ở [bản phát hành mới nhất](https://github.com/anhctm1997/hold-bar-circle-to-search/releases/latest) và bỏ qua `./build.sh`, hoặc tự build. APK tự build có khóa ký khác, nên muốn cài đè lên bản phát hành thì phải gỡ bản cũ trước.

```bash
./build.sh        # lần đầu sẽ tạo khóa ký trong key/, hãy giữ lại để cập nhật về sau
adb install out/cuchi.apk

P=vn.local.cuchi
G=com.google.android.googlequicksearchbox
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell settings put secure voice_interaction_service $G/com.google.android.voiceinteraction.GsaVoiceInteractionService
adb shell cmd statusbar add-tile $P/.BarTile
adb shell am start-foreground-service -n $P/.BarService
```

Trên OriginOS, bật thêm **Tự khởi chạy** và cho phép **tiêu thụ pin cao** cho app. Giữ lại ô của app trong bảng kéo xuống, vì nhờ nó app tự chạy lại sau khi khởi động máy.

### Nếu trợ lý bị xóa sau khi khởi động lại

OriginOS xóa trợ lý mặc định lúc khởi động nếu máy không có dịch vụ giọng nói mặc định hợp lệ. Chỉ trong trường hợp đó, hãy dùng dịch vụ rỗng của app (không bao giờ nghe hay ghi âm):

```bash
adb shell settings put secure voice_recognition_service vn.local.cuchi/.NoSpeech
```

Khi đó, app nào dùng dịch vụ giọng nói mặc định sẽ báo lỗi. Hoàn tác bằng `adb shell "settings put secure voice_recognition_service ''"`.

## Cơ chế hoạt động

1. `BarService` là dịch vụ chạy nền trước. Nó đặt một dải trong suốt (rộng 40% màn hình, tối đa 160 dp, cao 16 dp) lên thanh ngang bằng quyền hiển thị trên ứng dụng khác. Vuốt về màn hình chính vẫn hoạt động như cũ.
2. Chạm và giữ yên trong phạm vi 12 dp đủ 500 ms thì tính là giữ. Di ra xa hơn hoặc nhấc tay thì hủy.
3. Sau 80 ms, `GlowView` bắt đầu vẽ quầng sáng. Đây là một cửa sổ riêng, rộng hết màn hình, không nhận chạm, vẽ bằng shader AGSL, nên không phụ thuộc kích thước thanh ngang của từng máy.
4. Đủ thời gian, quầng sáng tắt, máy rung, và 50 ms sau `Assist` gửi lệnh. Khoảng chờ này để quầng sáng không lọt vào ảnh chụp màn hình của Google.
5. `Assist` gọi hàm `showSessionFromSession` của dịch vụ hệ thống `voiceinteraction` với tham số `omni.entry_point=1`. Hệ thống mở phiên trợ lý mặc định là app Google, và app Google hiện Circle to Search. App này không nhận được ảnh chụp màn hình.

### Cách app tự chạy lại

| Thành phần | Vai trò |
|---|---|
| `BarTile` | Ô trong bảng kéo xuống. Giao diện hệ thống kết nối tới ô này khi khởi động và sau khi app bị tắt, nhờ đó thanh được bật lại. Đây là cách đã chạy được trên OriginOS |
| `BootReceiver` | Bật thanh sau khi khởi động máy hoặc cập nhật app. Khi thử, OriginOS không khởi động app bằng đường này sau khi bật máy, dù đã cho Tự khởi chạy |
| `KeepAliveJob` | Lịch chạy khoảng 15 phút một lần, để dự phòng. OriginOS có thể trì hoãn |
| `NoSpeech` | Dịch vụ giọng nói rỗng, xem phần trên |

## Quyền app dùng

| Quyền | Để làm gì |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Dải nhận chạm và quầng sáng |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Giữ dải luôn hoạt động |
| `RECEIVE_BOOT_COMPLETED` | Chạy sau khi khởi động, giữ lịch dự phòng |

## Hạn chế

- `showSessionFromSession` là hàm nội bộ của Android. Bản cập nhật hệ thống có thể thay đổi hoặc chặn nó.
- App không bật được Circle to Search trên máy mà Google đã tắt tính năng này.
- Trợ lý mặc định phải là app Google, và mỗi lúc chỉ có một trợ lý.
- Không hoạt động khi màn hình khóa.
- Dải nhận chạm chiếm một vùng nhỏ ở giữa cạnh dưới, nên nút của app khác nằm đúng chỗ đó sẽ không bấm được.
- Một số app ngân hàng có thể không chấp nhận app hiển thị đè. Chưa thử trường hợp này.
- `targetSdkVersion` cố ý để 34: từ 35, chỉ có quyền hiển thị đè thì không đủ để bật dịch vụ từ nền.

## Dự án liên quan

[MiCTS](https://github.com/parallelcc/MiCTS) mở Circle to Search trên nhiều loại máy hơn, từ biểu tượng hoặc ô trong bảng kéo xuống.

Dự án không liên kết với Google hay vivo. Circle to Search là tính năng của Google.

## Giấy phép

[MIT](LICENSE)
