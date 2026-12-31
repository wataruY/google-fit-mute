# Google Fit 自動ミュート

Google Fit の「一定ペースのウォーキング」などで鳴るメトロノーム音を、ワークアウト中だけメディア音量（`STREAM_MUSIC`）を 0 にすることで自動消音し、終了時に元の音量へ復元する Android アプリです。

## ダウンロード

最新の APK は [GitHub Releases](https://github.com/wataruY/google-fit-mute/releases/latest) からダウンロードできます。

## 初回セットアップ（Android 13 以降）

1. Releases から APK をダウンロードしてインストールします。
2. アプリを開き、「かんたん初期設定」に沿って権限をオンにします。
   - 権限画面が「制限付き設定」でグレーアウトする場合は、アプリ内の **「アプリ情報を開く」** → 右上 **「︙」** → **「制限付き設定を許可」** を先に実行してください。
3. **「ユーザー補助」** をオンにします（Google Fit の通知がオフでも動作します）。
4. Google Fit の通知がオンの場合は **「通知へのアクセス」** もオンにすると、画面オフ中も確実に検知できます。

## ビルド・テスト

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

署名付き `release` APK をビルドする場合は、プロジェクトルートに `release.keystore` と `keystore.properties`（`.gitignore` 対象）を配置してください。
