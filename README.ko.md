<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GTNH 호환 패치

[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | **한국어**

> ⚠️ **면책 조항(꼭 읽어 주세요)**: 이 패치 레이어는 주로 AI 코딩 에이전트들이 협력하여 개발했습니다. 릴리스 1.0–1.5는 DeepSeek V4.1 Pro / Flash가 구현했고, 2026-12-14부터는 GPT-6.3-Astra가 구현을 주도하고 DeepSeek가 조사와 검토를 맡았습니다. 현재는 Codex가 이후 유지 관리를 담당하고 있습니다. 메인테이너는 전문 프로그래머가 아니며 코드를 완전히 이해하고 있지 않습니다. 따라서 **알 수 없는 결함, 호환성 문제 또는 데이터 위험이 남아 있을 수 있습니다**. 본인의 책임하에 사용해 주세요. 피드백은 환영하지만 신속한 수정을 보장하지는 않습니다. 관련 전문 지식이 있으신 분은 PR로 수정에 참여해 주시기 바랍니다.

## 프로젝트 목적

**ReplayMod 1.7.10(2.5.2)** 을 **GT New Horizons(GTNH) 2.9.0–2.9.2(Java 17–26 / lwjgl3ify)** 에서 녹화, 리플레이, 영상 내보내기에 사용할 수 있도록 호환성을 제공합니다. 이 호환 패치는 ReplayMod(MIT, 원작자 **CrushedPixel**, **johni0702**)를 위해 제작되었습니다.

**GTNH 2.9.3**: 녹화, 분할, 오버월드에서 개인 차원으로 이동하는 장면의 재생을 확인했습니다. 2.9.2 녹화 파일의 호환 사본도 1080p60 영상으로 내보냈습니다(171프레임, `libx264`).

## 설치

1. `Replaymod-2.5.2-GTNH-release2.1.jar` 파일을 다운로드한 뒤 GTNH 인스턴스의 `mods/` 폴더에 넣습니다.
2. 다음 **런타임 종속성**이 모두 설치되어 있는지 확인합니다(모두 필수).

   | 종속성 | 최소 버전 | 용도 |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 런타임 |
   | GTNHLib | 0.6.6 | GTNH 공용 라이브러리 |
   | LWJGL3ify | 1.5.7 (+ forgePatches) | Java 17+용 LWJGL3 호환 레이어 |

3. **원본** `replaymod-1.7.10-2.5.2.jar` 파일은 **반드시 제거해야 합니다**. 두 파일은 같은 모드 ID(`replaymod`)를 사용하므로 함께 불러오면 모드 중복 충돌이 발생합니다.
4. 게임을 실행하면 메인 메뉴에 **Replay Center** 항목이 나타납니다. ReplayMod의 키 바인딩으로 녹화를 시작하거나 중지할 수 있습니다.

## GTNH 업데이트 시 리플레이 데이터 옮기기

녹화 저장과 영상 내보내기가 끝나면 게임을 종료하고 기존 인스턴스를 백업하세요. 업데이트 후 새 인스턴스를 사용한다면 위의 설치 방법에 따라 호환되는 ReplayMod JAR 파일을 하나만 설치하고, 기존 게임 폴더에서 다음 항목을 새 인스턴스의 같은 위치로 복사하세요. 이름이 같은 파일은 덮어쓰지 말고 둘 다 보관하세요.

- **녹화 파일:** `raw/` 폴더, 모든 `.mcpr` 파일, 분할 전 백업을 포함해 `replay_recordings/` 폴더 전체를 복사하세요. 저장한 카메라 경로와 마커는 녹화 파일에 들어 있습니다. 분할된 녹화를 복구할 때 원본을 찾을 수 있도록 파일 이름과 폴더 구조를 유지하세요.
- **영상과 스크린샷:** `replay_videos/`와 `screenshots/`에서 필요한 파일을 복사하세요. `config/replaymod.cfg`에서 `recordingPath` 또는 `renderPath`를 변경했다면 실제 저장 폴더에서 복사하고 새 인스턴스에서도 경로를 확인하세요.
- **설정(선택 사항):** 기존 설정을 유지하려면 `config/replaymod.cfg`, `config/replaycompat.cfg`(하드웨어 내보내기 및 분할 경고), `config/replaymod-rendersettings.json`, `config/replaymod-screenshotsettings.json` 중 존재하는 파일을 복사하세요. `options.txt` 전체를 덮어쓰지 말고 조작 설정에서 단축키를 확인하세요.
- **FFmpeg:** 인스턴스 안에 설치했다면 `ffmpeg/` 폴더를 복사하거나 다시 설치하세요. 내보내기 전에 직접 지정한 실행 파일 경로와 출력 경로를 확인하세요. `.replay_cache/`와 `export.log`는 옮기지 않아도 됩니다.

**GTNH 2.9.2 → 2.9.3**: **Replay Center**에서 이전 녹화 파일 하나를 열고 **Create and edit a copy**를 선택하세요. 계속 편집하려면 이름이 `-GT New Horizons 2.9.3-compat.mcpr`로 끝나는 파일을 여세요. 기존 `-GTNH293-…` 사본도 열 수 있습니다. 이전 과정에서 원본은 삭제되지 않습니다. 재생과 저장된 카메라 경로를 확인한 후 원본이 필요 없으면 직접 삭제하세요.

등록된 블록이 없거나 기계 종류의 호환성을 확인할 수 없으면 불러오기가 차단될 수 있습니다. 이때는 기존 인스턴스를 사용하세요. 다른 버전 조합은 아직 검증하지 않았습니다.

## 영상 내보내기에는 FFmpeg 필요

ReplayMod는 영상을 내보내는 데 **FFmpeg**가 필요합니다. Windows에서는 다음 순서로 FFmpeg를 찾습니다.

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` (**권장**).
2. 찾지 못하면 **전체 게임 디렉터리**를 재귀적으로 검색하여 아무 위치에나 있는 `ffmpeg.exe` 파일을 찾습니다.
3. 두 방법 모두 찾지 못하면 내보낼 때 FFmpeg를 설치해야 한다는 메시지가 표시됩니다.

**설치 방법(하나 선택):**

- **권장:** 다운로드한 Windows용 `ffmpeg.exe` 파일을 `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` 경로에 둡니다. `<GAMEDIR>`은 해당 인스턴스의 `.minecraft` 또는 버전 디렉터리입니다.
- 또는 `ffmpeg.exe` 파일을 게임 디렉터리 아래 아무 위치에나 둡니다.

**다운로드:** <https://ffmpeg.org/download.html> 또는 <https://www.gyan.dev/ffmpeg/builds/>. `libx264`가 포함된 빌드를 선택하세요. essentials와 full 빌드 모두 작동합니다. 이 패치는 **FFmpeg 9.1 full_build**에서 내보내기를 확인했습니다.

## 하드웨어 내보내기(실험 기능)

하드웨어 내보내기는 기본적으로 꺼져 있습니다. 다음 단계는 기본 렌더러, 표준 MP4 프리셋 및 자동 설정에 적용됩니다.

1. **Render Settings**에서 기본 렌더러와 **MP4 - Default Quality**를 선택합니다. 첫 테스트에서는 1920×1080 해상도에서 안티앨리어싱을 끄고 시험해 보세요.
2. 명령줄 설정을 열고 **Hardware export (experimental) - off**를 클릭합니다. 확인 대화 상자의 내용을 읽고 **Enable**을 선택하세요.
3. 버튼에 결과가 표시될 때까지 기다립니다. 감지 중에 버튼을 다시 클릭하면 취소됩니다. 가속을 끄면 원래 인수로 돌아갑니다.

FFmpeg는 짧은 인코딩 테스트를 거쳐 처음으로 성공한 인코더를 사용합니다. Windows에서는 **NVENC → AMF → QSV** 순으로, Linux에서는 **NVENC**를 먼저 시도한 뒤 각 렌더링 장치에서 **VA-API → QSV** 순으로 테스트합니다. macOS에서는 **VideoToolbox**를 시도합니다. Linux와 macOS에서는 런처의 `PATH`에서 `ffmpeg`를 찾을 수 있어야 합니다. 모두 실패하면 기존 인수를 유지합니다. CUDA 축소는 NVENC를 사용하고 안티앨리어싱이 2×로 설정되어 있으며 축소 테스트를 통과한 경우에만 적용됩니다.

자동 설정을 사용하려면 기본 FFmpeg 명령과 수정되지 않은 프리셋을 사용해야 하며, 깊이 맵을 내보내지 않고 안티앨리어싱이 꺼져 있거나 2×여야 합니다. 출력 너비와 높이는 모두 4096 이하의 양의 짝수여야 합니다. 사용자 지정 명령과 인수는 변경되지 않습니다. 이전 빌드에서 NVIDIA 가속을 켰다면, 기능을 껐다가 다시 켜서 다른 제조사의 인코더도 확인하세요.

AMD 및 Intel GPU, macOS와 Linux는 아직 실제 장비에서 테스트하지 않았습니다. 문제가 발생하면 다시 시도하기 전에 `export.log`를 저장하고, GitHub Issue에 GPU, 드라이버, FFmpeg 버전과 렌더링 설정을 첨부해 주세요.

### 수동 내보내기 설정(선택 사항)

인수를 수동으로 변경하기 전에 자동 가속을 꺼 주세요.

그래픽 카드 종류와 관계없이 **Render Settings**에서 **Ctrl**을 누른 채 Render 또는 Add to Queue를 클릭하면 진행 화면이 덜 자주 갱신됩니다. 내보내는 동안 **Show Preview**의 선택을 해제할 수도 있습니다. 두 방법 모두 설정한 출력 프레임 속도를 유지합니다.

GPU와 드라이버가 H.264 NVENC를 지원하고 사용하는 FFmpeg에 `h264_nvenc`가 포함되어 있다면 **NVIDIA NVENC**를 수동으로 사용해 CPU 인코딩 부하를 줄일 수 있습니다. 셰이더 렌더링이나 GPU에서 프레임을 다시 읽어 오는 과정이 병목이면 내보내기 속도 향상이 제한될 수 있습니다.

1. 기본 렌더러와 **MP4 - Default Quality**를 선택하고 너비와 높이를 짝수로 설정합니다. 새 파일 이름으로 몇 초 동안 시험 내보내기를 해 보세요.
2. **Command Line Settings**에서 원래 두 입력란을 백업합니다. **Command**는 그대로 두고 **Command Line Arguments** 전체만 아래 한 줄로 바꿉니다. `%…%` 자리 표시자와 따옴표는 유지하고, 프리셋을 바꾼 뒤에는 인수를 다시 확인하세요.

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS%-an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 -pix_fmt yuv420p "%FILENAME%"
```

**이미 2× 안티앨리어싱을 사용하는 경우에만 CUDA로 축소할 수 있습니다.** FFmpeg가 `hwupload_cuda`와 `scale_cuda`를 지원한다면 다음 줄로 바꿔 NVENC로 인코딩하기 전에 GPU에서 너비와 높이를 각각 절반으로 줄이세요. 이는 ReplayMod의 기본 축소 방식을 대체합니다. 다른 안티앨리어싱 설정에서는 올바른 출력 크기를 유지하도록 첫 번째 줄을 사용하세요. 속도 향상만을 위해 2×를 켜면 게임이 네 배의 픽셀을 렌더링하므로 작업량이 늘어납니다.

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - -vf format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2 -an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 "%FILENAME%"
```

**확인 및 복원:** 게임 디렉터리의 `export.log`에서 `Stream mapping` 아래에 `h264_nvenc`가 있는지 확인하고 해상도, 품질, 소요 시간을 비교합니다. 내보내기에 실패하거나 개선이 없다면 인수 옆의 `X`를 클릭해 프리셋을 초기화하거나 백업한 두 입력란을 복원하세요. `X`를 누르면 사용자 지정 FFmpeg 경로도 지워집니다. 실기 검증된 AMD 설정은 커뮤니티 PR을 통해 공유해 주시면 환영합니다.

## 질문 및 문제 보고 안내

[mclo.gs](https://mclo.gs/)에 로그를 업로드하고 GTNH 버전과 추가로 설치한 모드를 함께 적어 주세요. 다른 방법으로 공유한 로그만으로는 문제의 원인을 파악하기에 정보가 부족할 수 있습니다.

로그를 업로드하지 않고 충돌 스크린샷만 제공하며 추가로 설치한 모드도 적지 않으면, 해당 Issue는 **Not planned**로 닫힐 가능성이 높습니다.

원활한 소통을 위해 Issue는 **중국어 또는 영어**로 제출해 주세요.

## 업데이트 기록

**v1.0** — [replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat) 프로젝트의 탐색에서 영감을 얻은 최초 릴리스입니다. ReplayMod가 GTNH 환경에서 실행되도록 하며, 다른 호환성 기능은 포함하지 않습니다.

**v1.1** — 모드가 추가한 차원 사이를 이동할 때 리플레이가 충돌하던 문제를 수정했습니다.

**v1.2** — JourneyMap이 NullPointerException(NPE)을 쏟아 내며 로그를 가득 채우던 문제를 수정했습니다.

**v1.3** — 리플레이에서 시간을 이동할 때 머신 GUI가 반복해서 열리고 겹치던 문제를 수정했습니다.

**알려진 문제:** GTNH는 규모가 큰 모드팩으로 메모리를 많이 사용합니다. 장거리 되감기를 하면 OutOfMemoryError(OOM)가 발생할 수 있으므로 메모리가 부족한 환경에서는 사용하지 마세요. 억제된 화면이 ModularUI2 로그 잡음을 만들 수 있지만 무시해도 되며 게임 플레이에는 영향을 주지 않습니다.

**v1.4** — Tinkers’ Construct의 Crafting Station 인터페이스를 열 때 게임이 충돌하던 문제를 수정했습니다.

**v1.5** — v1.4 수정으로 인해 Crafting Station 인터페이스가 투명하게 보이던 문제를 수정했습니다.

**v1.6 — 중요 업데이트.** 최신 GT 툴킷으로 인해 리플레이 전체가 멈출 수 있던 문제를 수정했습니다. v1.3의 방식을 확장하여 리플레이 중 머신 GUI가 열리거나 닫히는 것을 억제하고, 리플레이 편집에 방해되지 않도록 했습니다. GUI 억제는 설정 파일에서 다시 조정할 수 있습니다.

**v1.7 — 중요 업데이트: 주요 결함 수정.** 녹화 또는 영상을 분할할 때 지형 청크 패킷이 누락되던 문제를 수정했습니다. 바닐라와 GTNH에서 수정된 지형의 차이로 인해 녹화를 불러오지 못하거나 리플레이에 지형이 보이지 않을 수 있었습니다. **신규 기능: 지형 복구.** 분할 전의 리플레이를 기준으로 사용하여 v1.7 이전에 만든 리플레이의 누락된 지형을 복원하며, 청크 패킷 누락으로 인해 공허만 보이는 상황을 방지합니다.

**발생할 수 있는 문제:** 분할 지점이 차원 전환 지점과 겹치면 게임이 충돌할 수 있습니다. 재현하기 어려워 아직 확인되지 않았습니다.

**v1.8** — 셰이더를 켠 상태에서 Angelica가 리플레이 카메라 엔티티를 렌더링하여 플레이어 모양의 그림자가 나타날 수 있던 문제를 수정했습니다.

**알려진 문제:** GTNH는 Angelica와 현실적인 어둠 모드를 사용합니다. Complementary 시리즈 이외의 셰이더 팩에서는 어두운 곳이 잘 보이지 않을 수 있습니다. 문제를 확인할 때는 먼저 Darkerer 모드를 제거한 뒤 시험해 보세요.

**v2.0 — 중요 업데이트.** 내보내기용 실험적 하드웨어 가속을 추가했습니다. NVIDIA(권장), AMD, Intel 그래픽 카드를 감지하고 인수를 자동으로 설정할 수 있습니다. AMD와 Intel은 해당 하드웨어에서 아직 검증되지 않았습니다. 또한 리플레이 중 FindIt에서 T 키로 아이템을 검색할 때 카메라 방향이 바뀌던 문제도 수정했습니다.

**v2.1 — 이전 녹화 파일 가져오기.** GTNH 2.9.2 녹화 파일의 호환 사본을 2.9.3에서 편집하고 내보낼 수 있습니다. 이전 WAILAPlugins 설정 때문에 지형이 보이지 않던 문제를 수정했습니다. macOS와 Linux용 실험적 하드웨어 인코딩을 추가했습니다.

## 향후 계획

- 황혼의 숲(Twilight Forest)의 보호 결계가 카메라 시야를 방해하는 문제를 수정합니다. 해결 난이도가 높습니다.
- Qz-UILib를 사용하여 ReplayMod 인터페이스를 리팩터링하고 더 현대적인 편집 환경을 제공합니다. 가까운 시일 내에 진행할 계획은 없습니다.

## 감사의 말

- ReplayMod 원작자: **CrushedPixel**, **johni0702**.
- 호환 패치 레이어 아이디어의 작성자 Luoxueruoling과 [replaymod-gtnh-compat](https://github.com/Luoxueruoling/replaymod-gtnh-compat) 프로젝트.
- AI 지원 도구: DeepSeek V4.1-Flash-1214, ChatGPT 6.3-Astra, Codex, DSH.
