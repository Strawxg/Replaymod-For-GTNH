# ReplayMod 1.7.10 · GT New Horizons 互換パッチ

[简体中文](README.md) | [English](README.en.md) | **日本語** | [한국어](README.ko.md)

> **ReplayMod 1.7.10（2.5.2）** を **GTNH 2.9.0 – 2.9.2（Java 17–26 / lwjgl3ify）** で正常動作させます：
> 録画、リプレイ、動画の書き出し。
> ReplayMod（MIT、原作者 **CrushedPixel** / **johni0702**）をベースにしています。

**現在のバージョン：Release 1.6** · 対応 jar：`Replaymod-2.5.2-GTNH-release1.6.jar`

**1.6 の更新**：ReplayMod の単発ホットキー（Controlling が `KeyBinding.onTick` をキャンセルして `KeyBindingEventCallback` が発火しないことによる不具合、テンキーキーを含む）を修正しました。また、リプレイ中の画面抑制を追加しました：リプレイ中は ModularUI2（GT 機械）画面を表示せず、通常再生・ジャンプ中は第三者のコンテナ画面（チェスト、バックパック、EnderIO の導管など）がタイムラインに重なるのを拒否します。通常プレイには影響しません。詳細は下の「既知の制限」と設定を参照してください。

> ⚠️ **免責事項（必読）**：このパッチレイヤーの実装は**主に AI コーディングエージェントの協働によって行われました**（1.0–1.5 版は DeepSeek V4.1 Pro / Flash、2026-12-14 以降は GPT-6.3-Astra が主担当、DeepSeek が調査とレビューを担当）。メンテナーはプロのプログラマーではなく、コードを完全に理解しているわけではありません。そのため、**未知の不具合・互換性問題・データリスクが存在する可能性があります**。**自己責任**でご利用ください。フィードバックは歓迎しますが、修正を保証するものではありません。

---

## これは何か

このリポジトリは**パッチレイヤー（patch layer）**であり、ReplayMod のソースを再コンパイルしません。代わりに、実行時に Mixin/ASM を使って公式の
`replaymod-1.7.10-2.5.2.jar` にパッチを注入し、GTNH に必要なランタイム依存（UniMixins / GTNHLib / LWJGL3ify）を追加します。

- **ReplayMod / Forge / Minecraft のソースコードは一切含みません**（[`NOTICE.md`](NOTICE.md) を参照）。
- 成果物は公式 jar を**完全に置き換える**パッチ jar です（元の全クラス + パッチレイヤーを含む）：
  **元の ReplayMod を別途入れる必要はありません**。

## インストール

1. `Replaymod-2.5.2-GTNH-release1.6.jar` をダウンロードし、GTNH インスタンスの `mods/` に入れます。
2. `mods/` に以下の**ランタイム依存**が入っていることを確認します（すべて必須）：

   | 依存 | 最低バージョン | 説明 |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 ランタイム |
   | GTNHLib | 0.6.6 | GTNH 共通ライブラリ |
   | LWJGL3ify | 1.5.7（+ forgePatches） | Java 17+ 用 LWJGL3 互換レイヤー |

3. **元の** `replaymod-1.7.10-2.5.2.jar` を**必ず削除**してください：modid が同じ（`replaymod`）ため、両方入れると重複読み込みの競合が起きます。
4. ゲームを起動すると、メインメニュー右側に「回放中心」エントリが表示されます。ReplayMod のキー設定（デフォルト）で録画の開始/停止ができます。

## 動画の書き出しには ffmpeg が必要

ReplayMod の動画書き出しは **ffmpeg** に依存します。Windows では次の順で探します：

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe`（**推奨**）
2. 見つからなければ、**ゲームディレクトリ全体**を再帰的に検索して任意の `ffmpeg.exe` を探す
3. どちらも見つからない → 書き出し時に「要渲染视频需要安装 ffmpeg」（ffmpeg のインストールが必要）と表示

**インストール方法（どちらか）**：

- **推奨**：ダウンロードした Windows 版 `ffmpeg.exe` を
  `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` に置く
  （`<GAMEDIR>` はそのインスタンスの `.minecraft` / バージョンディレクトリ）。
- または：`ffmpeg.exe` をゲームディレクトリの任意の場所に置く。

**ダウンロード**：<https://ffmpeg.org/download.html> または <https://www.gyan.dev/ffmpeg/builds/>
（`libx264` を含むビルドが必要。essentials / full のどちらでも可）。
このパッチは **ffmpeg 9.1 full_build** で書き出しを確認済みです。

> デフォルトの書き出しコマンド：
> `-y -f rawvideo -pix_fmt bgra -s <W>x<H> -r <FPS> -i - -an -c:v libx264 -b:v <ビットレート> -pix_fmt yuv420p "<out.mp4>"`
> このコマンドは ffmpeg 7/8/9 で動作します。

## シェーダー互換性の警告（照明モード）

ReplayMod の照明モード（FullBrightness）は、バニラの `gammaSetting` を変更する（Gamma モードでは 1000）か夜視効果を付与するだけで、作用するのはバニラの lightmap テクスチャです。シェーダーを有効にすると照明はシェーダーパック側が計算するため、機能するかどうかはパックの互換性次第です：

- **動作確認済み**：Complementary Unbound r5.10（`screenBrightness > 1.0` を fullbright として明示的に処理）。
- **非互換を確認**：BSL v10.1.8、Steadfast 0.9.0 —— 生の lightmap 座標から明るさを独自計算し、`screenBrightness > 1` を読み取りも認識もしないため、リプレイ中に照明モードを有効にしても暗い場所が見えません（Darkerer などのリアルダーク系 MOD を併用するとさらに暗くなります）。fullbright 対応のない他のシェーダーパックでも同様の問題が起こり得ます。
- これはシェーダーパックと ReplayMod 照明モードの互換性の問題であり、**ReplayMod や本パッチの不具合ではありません**。シェーダーをオフにするか互換パックに切り替えれば照明モードは復帰します。シェーダー有効時の動画書き出し画面も同様に影響を受けます（書き出しは現在の描画結果そのまま）。
- 照明モード有効時に非互換パックを検知して警告または一時的に無効化するなどは今後の検討課題とします。

## 既知の制限（Release 1.6 で許容）

- **リプレイ中の JourneyMap の NPE 連続出力は 1.2 で修正済み**：以前はディメンションを切り替えるたびに
  `Couldn't get service name: java.lang.NullPointerException ... getRealmsServerName()` のスタックトレースが記録されていましたが、現在は出ません
  （リプレイ中は JourneyMap に固定のワールド名を渡します。リプレイ以外の挙動は変わりません）。

- **未登録ディメンションへの移動はスキップされる（1.1 でクラッシュ修正）**：例として PersonalSpace の個人ディメンション（ディメンション 180）。
  以前は `IllegalArgumentException: Could not get provider type ...` で落ちていましたが、現在は**現在のワールドを保持**し、ログに 1 行
  `[replaycompat] skipped respawn to unregistered dimension N` を出すだけになります。代償として、その区間のディメンション切り替えは行われません（前のディメンションのまま再生されます）。
  判定は `DimensionManager.isDimensionRegistered` のみで、ディメンション名は一切固定していません。Galacticraft など通常登録されるディメンションの挙動は変わりません。
- **ジャンプ後のコンテナ画面は自動で片付きます（1.3 の新機能）**：リプレイで時間をジャンプすると、録画時に開いていた
  GT 機械 GUI / NEI / チェストなどが再生側で再び開きます。以前はそれらがタイムラインの上に残り、1 つずつ ESC で閉じる
  必要がありました。1.3 ではジャンプ時にガードを武装し、外部の `GuiContainer` 画面の表示を
  `Minecraft#displayGuiScreen` で拒否し、jGui ラッパーの残骸も破棄します。ガードは「リプレイ時間がジャンプ先 +5 秒を
  超える」か 60 秒で解除されます。チャット、ESC メニュー、ReplayMod 自身の画面は一切影響を受けません。
- **リプレイ中の他 MOD のコンテナ画面は表示されなくなりました（1.6 新規）**：リプレイ中（通常再生、一時停止、8x、ジャンプ、書き出しを含む）は GT 機械（ModularUI2）、チェスト、バックパック、EnderIO 導管などの第三者のコンテナ画面が表示されず、タイムラインを覆うことがなくなりました。ReplayMod 自身の画面、チャット、ESC メニューは影響を受けず、通常のゲーム動作も変わりません。`config/replaycompat.cfg` の `suppressModularUiGuis`（MUI パケット）と `suppressReplayContainerGuis`（コンテナ画面）を `false` にすると元に戻せます。
- **長距離の巻き戻しはメモリ不足になることがあります**：巻き戻すと ReplayMod はワールドを再構築し、録画の先頭から
  再生し直します（`doJump` のループが目標を録画の最後まで押し進めることもあり、75 分の録画を丸ごと再生して 37 秒
  かかった例があります）。5 GB では OOM になります。**6–16 GB** を推奨し、長距離の巻き戻し前にはクライアントを
  再起動してください。
- **リプレイ中に抑制された GT 機械画面（ModularUI2）は 1.6 から構築前にブロックされる**ため、`ModularUI: Failed to resize sub tree ...` のチャット表示やログ NPE は通常出なくなりました。`suppressModularUiGuis` を `false` にすると再び発生する場合があります。
- **ワールド読み込み完了後に録画を開始すると、地形 / プレイヤーエントリが欠けることがある**：ReplayMod はチャンク/プレイヤーが最初に到着したときにしか記録しません。
  *推奨*：ReplayMod の **AUTO_START_RECORDING（自動録画開始）** を有効にし、ワールドに入った時点から録画する。
- **リプレイ中の「プレイヤーが消える」は通常カメラの問題**（一人称または観戦中のプレイヤーにカメラが付いている）であり、エンティティの消失ではありません。フリーカメラで確認してください。
- より完全な既知の問題は [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md) を参照。

- **分割したリプレイの後半で地形が読み込まれないことがある（2026-12-06 追加）** — リプレイセンターで録画を `_0` / `_1` に分割すると、後半を開いたときプレイヤー周辺のチャンクが表示されないことがあります（夜空、足元に地面がない）。
  原因は、分割時に ReplayMod の ReplayStudio がワールドスナップショットを**バニラ 1.7.10** のパケット形式で書き直すことです。GTNH の ChunkAPI / EndlessIDs はチャンクパケット形式を拡張しているため、クライアントは解析に失敗してそれらを破棄します。
  Alpha 系列には実験的なオフライン修復手段があります（本リポジトリには未収録）。`raw\` の元の録画から地形パケット（生バイトのまま、デコードしない）を取り出し、後半の `S01 JoinGame` の直後に挿入しますが、**実機検証はまだ**です。1.5 では、エディタで「分割を挿入」して「適用」を押すと確認ダイアログが先に表示されます（続行 / キャンセル / バックアップして続行、今後表示しないも可）。
  *推奨*：分割後の後半で 0 秒から地形が出ることを期待しない。または修復ツールの検証が済むまで分割を控える。
- **分割後の後半では、分割前に開いていたコンテナ画面が 0 秒時点で重なることがある（2026-12-06 追加、1.6 の画面抑制で解消）** — スナップショットが分割前の ModularUI2 画面状態（約 1.8 万パケット）を t=0 で再生しますが、1.6 からリプレイ中のコンテナ画面と MUI2 パケットは抑制されるため、この重なりは発生しなくなりました（後半の地形欠落は未修正、1.5 の確認ダイアログは残ります）。録画自体には影響しません。
- **リプレイのホットキー（1.6 で修正）**：GTNH（Controlling あり）では `KeyBinding.onTick` がキャンセルされ `KeyBindingEventCallback` が発火しないため、単発キーの ReplayMod ホットキー（テンキーや H など）が効きませんでした。1.6 では毎 tick の補償とフォーカス保護を追加し、テンキーと非競合キーが正常に動作します。赤枠の競合キーは変更しません。`enableReplayKeyEventFallback=false` で補償を無効にできます。
- **リプレイ中に Tinkers' Construct のクラフトステーション画面を開くとクラッシュする（1.4 で修正、1.5 でチェストなしの回帰を修正）** — リプレイにはコンテナの管理情報がなく、`CraftingStationGui.drawChest` が null の `ChestLayout` を参照して NPE になります（上流 TConstruct の不具合）。**1.4 から描画入口に防御ガードを追加**しましたが、1.4 のガードは「隣接チェストなし」（レイアウトが null で正常）でも背景描画をキャンセルし、GUI が透明になっていました。**1.5 では最初に隣接チェストの有無を判定し、チェストなしは TConstruct 本来の処理に任せ、「チェストありでレイアウト欠落」の場合のみ再構築または背景スキップ**を行います。チェスト付き画面は 1.4 と同じ挙動です。*推奨*：1.5 以降。

## ビルド（任意、ソースから jar を再現）

詳細は [`docs/BUILDING.md`](docs/BUILDING.md)。必要：

- **JDK 8**（パッチレイヤーのコンパイル）、**JDK 25 + Gradle 9.4.1**（RFG で逆コンパイルベース `recompiled_minecraft-1.7.10.jar` を生成）
- コンパイル依存（**リポジトリには含まれません**）：公式 `replaymod-1.7.10-2.5.2.jar`、Forge 1.7.10 dev jar、launchwrapper、netty、gson、guava、asm、AE2 など
- 2 ステップ：`tools/build.ps1` でパッチレイヤーをコンパイル → `tools/apply.ps1` で公式 jar に注入

## ライセンスとクレジット

- このパッチレイヤーは **MIT** で公開されています（[`LICENSE`](LICENSE) を参照）。
- **ReplayMod**（MIT、原作者 **CrushedPixel**、**johni0702**）をベースにしています。パッチ jar には元の `LICENSE.txt` が保持されています。
- サードパーティの通知は [`NOTICE.md`](NOTICE.md)、アップストリームとの正確な関係（対象 jar の SHA-256 を含む）は [`UPSTREAM.md`](UPSTREAM.md) を参照。
- アイデアの出典：このパッチレイヤー方式は [`replaymod-gtnh-compat`](https://github.com/Luoxueruoling/replaymod-gtnh-compat) プロジェクトの試みに触発されました。感謝します。
