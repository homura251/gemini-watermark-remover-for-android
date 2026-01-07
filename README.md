# Gemini Watermark Remover (Android)

一款**完全离线**的 Android 工具应用，用于移除 Google Gemini 生成图片右下角可见水印（基于反向 Alpha 混合，像素级还原）。

## 功能（MVP）

- 从系统文件选择器导入图片（`ACTION_GET_CONTENT`）
- 接收其他应用分享（`ACTION_SEND`）
- 一键去水印（JNI + C++，原图像素不经重新编码）
- 保存到相册：`DCIM/GeminiClean/`，文件名自动追加 `_clean`
- 隐私：`AndroidManifest.xml` 不申请 `INTERNET` 权限

## 开发环境

- Android Studio Hedgehog / Iguana（或更新）
- JDK 17
- Android SDK 34 + NDK（用于构建 native）

## 构建

```bash
./gradlew :app:assembleDebug
```

## Release 打包（需要签名）

默认情况下，`release` 会使用 **debug keystore** 签名以便直接安装测试；如需用于正式分发/上架，请按下方配置 `keystore.properties`。

1) 生成 keystore（示例）：

```bash
keytool -genkeypair -v -keystore upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

2) 在项目根目录创建 `keystore.properties`（不要提交）：

```properties
storeFile=upload.jks
storePassword=YOUR_PASSWORD
keyAlias=upload
keyPassword=YOUR_PASSWORD
```

3) 打包：

```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

输出位置：
- `app/build/outputs/apk/release/`
- `app/build/outputs/bundle/release/`
