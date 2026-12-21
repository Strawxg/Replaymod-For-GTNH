<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/Ocean.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/Frost.png">
    <img src="docs/images/Frost.png" alt="ReplayMod for GT New Horizons" width="160" height="160">
  </picture>
</p>

# ReplayMod 1.7.10 · GT New Horizons 호환 패치

[简体中文](README.md) | [English](README.en.md) | [日本語](README.ja.md) | **한국어**

> **ReplayMod 1.7.10(2.5.2)** 을 **GTNH 2.9.0 – 2.9.2(Java 17–26 / lwjgl3ify)** 에서 정상 동작시킵니다:
> 녹화, 리플레이, 영상 내보내기.
> ReplayMod(MIT, 원작자 **CrushedPixel** / **johni0702**) 기반입니다.

**현재 버전: Release 2.0** · 대응 jar: `Replaymod-2.5.2-GTNH-release2.0.jar`(`10,946,585` 바이트, `SHA-256 00D7B2EF2F7C70CA2DC0D99028F7EAAEB2787076716406CC9F23D8502CB9BB09`)

**2.0 변경 사항**

- **FindIt 아이템 검색**: 리플레이에서 보관함 위치 정보를 받아도 자유 카메라의 방향이 바뀌지 않습니다. 검색 결과 강조 표시와 일반 플레이 중 자동 시점 전환 설정은 그대로 유지됩니다.
- **하드웨어 인코딩 (실험 기능)**: 기본값은 꺼짐입니다. 기능을 켜면 사용할 수 있는 인코더를 테스트하고 지원되는 내보내기 작업에 맞춰 인수를 자동으로 입력합니다.

> ⚠️ **면책 조항(필독)**: 이 패치 레이어의 구현은 **주로 AI 코딩 에이전트들의 협업으로 이루어졌습니다**(1.0–1.5 버전은 DeepSeek V4.1 Pro / Flash, 2026-12-14부터는 GPT-6.3-Astra가 주 구현, DeepSeek이 조사와 검토를 담당). 관리자는 전문 프로그래머가 아니며 코드를 완전히 이해하지 못합니다. 따라서 **알 수 없는 결함, 호환성 문제 또는 데이터 위험이 존재할 수 있습니다**. **자기 책임**으로 사용하십시오. 피드백은 환영하지만 수정을 보장하지는 않습니다.

---

## 이것은 무엇인가

이 저장소는 **패치 레이어(patch layer)** 이며, ReplayMod 소스를 재컴파일하지 않습니다. 대신 런타임에 Mixin/ASM을 사용해 공식
`replaymod-1.7.10-2.5.2.jar` 에 패치를 주입하고, GTNH에 필요한 런타임 의존성(UniMixins / GTNHLib / LWJGL3ify)을 추가합니다.

- **ReplayMod / Forge / Minecraft 소스 코드를 일절 포함하지 않습니다**([`NOTICE.md`](NOTICE.md) 참조).
- 산출물은 공식 jar를 **완전히 대체하는** 패치 jar입니다(원본 전체 클래스 + 패치 레이어 포함):
  **원본 ReplayMod를 따로 넣을 필요가 없습니다**.

## 설치

1. `Replaymod-2.5.2-GTNH-release2.0.jar` 를 다운로드하여 GTNH 인스턴스의 `mods/` 에 넣습니다.
2. `mods/` 에 다음 **런타임 의존성**이 있는지 확인합니다(모두 필수):

   | 의존성 | 최소 버전 | 설명 |
   |---|---|---|
   | UniMixins | 0.1.7 | Mixin 0.8.7 런타임 |
   | GTNHLib | 0.6.6 | GTNH 공용 라이브러리 |
   | LWJGL3ify | 1.5.7 (+ forgePatches) | Java 17+ 용 LWJGL3 호환 레이어 |

3. **원본** `replaymod-1.7.10-2.5.2.jar` 를 **반드시 제거**하십시오: modid가 동일(`replaymod`)하므로 둘 다 넣으면 중복 로딩 충돌이 발생합니다.
4. 게임을 실행하면 메인 메뉴 오른쪽에 "回放中心" 항목이 나타납니다. ReplayMod 키 바인딩(기본)으로 녹화 시작/중지를 할 수 있습니다.

## 영상 내보내기에는 ffmpeg 필요

ReplayMod의 영상 내보내기는 **ffmpeg** 에 의존합니다. Windows에서는 다음 순서로 찾습니다:

1. `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` (**권장**)
2. 없으면 **게임 디렉터리 전체**를 재귀 검색하여 아무 `ffmpeg.exe` 나 찾음
3. 둘 다 없으면 → 내보낼 때 "要渲染视频需要安装 ffmpeg"(ffmpeg 설치 필요) 표시

**설치 방법(둘 중 하나)**:

- **권장**: 다운로드한 Windows용 `ffmpeg.exe` 를
  `<GAMEDIR>\ffmpeg\bin\ffmpeg.exe` 에 둡니다
  (`<GAMEDIR>` 는 해당 인스턴스의 `.minecraft` / 버전 디렉터리).
- 또는: `ffmpeg.exe` 를 게임 디렉터리 어디든 둡니다.

**다운로드**: <https://ffmpeg.org/download.html> 또는 <https://www.gyan.dev/ffmpeg/builds/>
(`libx264` 가 포함된 빌드 필요; essentials / full 모두 가능).
이 패치는 **ffmpeg 9.1 full_build** 에서 내보내기를 확인했습니다.

## 하드웨어 인코딩 (실험 기능)

1. 렌더링 설정에서 기본 렌더링 방식과 MP4 일반 화질 프리셋을 선택합니다. 처음에는 1920×1080 해상도에서 안티앨리어싱을 끄고 테스트해 보세요.
2. 명령줄 설정에서 **Hardware export (experimental) - off**를 클릭한 뒤 확인 창에서 **Enable**을 선택합니다.
3. 버튼에 감지 결과가 표시될 때까지 기다립니다. 감지 중에 다시 클릭하면 취소할 수 있습니다. 기능을 끄면 원래 인수로 돌아갑니다.

FFmpeg가 **NVIDIA NVENC → AMD AMF → Intel QSV** 순서로 시험 인코딩을 진행하고 처음으로 성공한 인코더를 사용합니다. 모두 실패하면 원래 인수를 사용합니다. CUDA 축소는 안티앨리어싱이 2×로 설정되어 있고 NVENC가 선택되었으며 CUDA 테스트까지 통과한 경우에만 적용됩니다.

자동 입력은 기본 FFmpeg 명령과 원본 프리셋을 사용하고 깊이 맵을 내보내지 않으며 안티앨리어싱이 꺼져 있거나 2×일 때만 적용됩니다. 출력 너비와 높이는 각각 4096 이하의 양의 짝수여야 합니다. 사용자 지정 명령과 인수는 유지됩니다. 이전 버전에서 NVIDIA 가속만 사용했다면 기능을 껐다가 다시 켜야 다른 제조사의 인코더도 감지합니다.

AMD와 Intel GPU에서는 아직 실기 테스트를 진행하지 못했습니다. 문제가 발생하면 다시 시도하기 전에 `export.log`를 저장하고 GPU, 드라이버, FFmpeg 버전 및 렌더링 설정과 함께 GitHub Issues에 알려 주세요.

### 내보내기 인수 수동 설정 (선택 사항)

수동으로 설정하기 전에 자동 가속을 꺼 주세요.

그래픽 카드 종류와 관계없이 렌더링 설정에서 **Ctrl**을 누른 채 렌더링 시작 또는 대기열 추가 버튼을 클릭하면 진행 화면을 덜 자주 갱신합니다. 내보내는 동안 **Show Preview**를 끌 수도 있습니다. 두 방법 모두 출력 프레임 속도를 유지합니다.

**NVIDIA NVENC**로 CPU 부하를 줄일 수 있습니다. H.264 NVENC를 지원하는 GPU와 드라이버, `h264_nvenc`가 포함된 FFmpeg가 필요합니다. 셰이더 렌더링이나 GPU에서 프레임을 읽어 오는 과정이 느리면 효과가 제한적일 수 있습니다.

1. 기본 렌더러와 **MP4 - Default Quality**를 선택하고 가로와 세로를 짝수로 설정합니다. 새 파일 이름으로 몇 초만 시험해 보세요.
2. **Command Line Settings**에서 두 입력란의 원래 값을 복사해 둡니다. **Command**는 그대로 두고 **Command Line Arguments** 전체를 아래 한 줄로 바꿉니다. `%…%` 자리표시자와 따옴표를 유지하고 프리셋을 변경하면 인수를 다시 확인하세요.

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS%-an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 -pix_fmt yuv420p "%FILENAME%"
```

**이미 안티앨리어싱을 2×로 설정한 경우에만 CUDA로 축소할 수 있습니다.** FFmpeg가 `hwupload_cuda`와 `scale_cuda`를 지원한다면 아래 한 줄로 교체하세요. ReplayMod의 기본 축소 처리를 대신해 GPU에서 가로와 세로를 각각 절반으로 줄인 뒤 NVENC로 인코딩합니다. 다른 배율에서는 출력 크기가 달라지므로 첫 번째 예시를 사용하세요. 2×는 렌더링할 픽셀 수가 네 배가 되므로 속도를 높이려고 켤 필요는 없습니다.

```text
-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - -vf format=nv12,hwupload_cuda,scale_cuda=iw/2:ih/2 -an -c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0 "%FILENAME%"
```

**확인 및 복원**　게임 폴더의 `export.log`에서 `Stream mapping`에 `h264_nvenc`가 표시되는지 확인하고 해상도, 화질, 소요 시간을 비교하세요. 실패하거나 효과가 없으면 인수 옆의 `X`로 프리셋을 복원하거나 저장해 둔 두 값을 다시 입력하세요. `X`는 사용자 지정 FFmpeg 경로도 지웁니다. AMD 설정은 실제 기기에서 검증한 커뮤니티 PR을 기다리고 있습니다.

## 셰이더 호환성 경고(조명 모드)

ReplayMod의 조명 모드(FullBrightness)는 바닐라 `gammaSetting`을 변경(Gamma 모드에서 1000)하거나 야시 효과를 부여할 뿐이며, 원본 lightmap 텍스처에만 영향을 줍니다. 셰이더를 켜면 조명은 셰이더 팩이 계산하므로, 모드가 동작하는지는 팩의 호환성에 달려 있습니다:

- **확인된 정상 동작**: Complementary Unbound r5.10(`screenBrightness > 1.0`을 fullbright로 명시적으로 처리).
- **확인된 비호환**: BSL v10.1.8, Steadfast 0.9.0 — 원본 lightmap 좌표로 밝기를 직접 계산하며 `screenBrightness > 1`을 읽지도 인정하지도 않으므로, 리플레이 중 조명 모드를 켜도 어두운 영역이 보이지 않습니다(Darkerer 같은 실제 어둠 모드와 함께 쓰면 더 어둡습니다). fullbright 호환이 없는 다른 셰이더 팩에서도 같은 문제가 생길 수 있습니다.
- 이는 셰이더 팩과 ReplayMod 조명 모드 사이의 호환성 문제이며, **ReplayMod나 이 패치의 결함이 아닙니다**. 셰이더를 끄거나 호환되는 팩으로 바꾸면 조명 모드가 복구됩니다. 셰이더를 켠 상태의 영상 내보내기에도 같은 영향을 줍니다(내보내기는 현재 렌더링되는 화면을 그대로 기록).
- 조명 모드 활성화 시 비호환 팩을 감지해 경고하거나 일시적으로 비활성화하는 호환 처리는 추후 검토 과제로 남겨 둡니다.
- **셰이더 사용 시 프리 카메라의 플레이어 모양 그림자(1.8에서 수정, A3-M)** — 위의 조명 모드 호환성 문제와는 무관합니다. 1.8부터 리플레이가 합성한 `CameraEntity`는 `RenderManager`의 엔티티 디스패치 진입점에서 건너뛰어져 셰이더의 shadow map에 들어가지 않습니다. 녹화된 플레이어, 관전 대상 및 다른 엔티티의 그림자는 그대로입니다. GTNH 2.9.2(Angelica 2.2.46)에서 SteadFast 0.9.0 및 Complementary Unbound r5.10으로 플레이어 그림자를 끄지 않고 실기 확인했습니다. BSL은 로드만 하고 시각 검증하지 않았으며, 다른 셰이더 팩/버전은 일일이 검증하지 않았습니다.

## 알려진 제한(Release 2.0 허용)

- **리플레이 중 JourneyMap의 NPE 반복 출력은 1.2에서 수정됨**: 이전에는 차원을 전환할 때마다
  `Couldn't get service name: java.lang.NullPointerException ... getRealmsServerName()` 스택 트레이스가 쌓였지만 이제는 나오지 않습니다
  (리플레이 중에는 JourneyMap에 고정된 월드 이름을 넘겨줍니다. 리플레이 외 동작은 그대로입니다).

- **미등록 차원으로의 이동은 건너뜀(1.1에서 크래시 수정)**: 예를 들어 PersonalSpace의 개인 차원(차원 180).
  이전 버전은 `IllegalArgumentException: Could not get provider type ...` 로 죽었지만, 이제는 **현재 월드를 유지**하고 로그에 한 줄
  `[replaycompat] skipped respawn to unregistered dimension N` 만 남깁니다. 대신 해당 구간의 차원 전환은 실제로 일어나지 않습니다(이전 차원에서 계속 재생).
  판정은 `DimensionManager.isDimensionRegistered` 하나뿐이며 차원 이름은 전혀 고정하지 않습니다. Galacticraft 등 정상 등록된 차원의 동작은 그대로입니다.
- **점프 후 컨테이너 화면이 자동으로 정리됩니다(1.3 신규)**: 리플레이에서 시간을 점프하면 녹화 당시 열려 있던
  GT 기계 GUI / NEI / 상자 등이 재생 중에 다시 열립니다. 예전에는 그것들이 타임라인 위에 남아 하나씩 ESC로 닫아야
  했습니다. 1.3부터는 점프 시 가드를 무장해 외부 `GuiContainer` 화면 표시를 `Minecraft#displayGuiScreen`에서 거부하고
  jGui 래퍼 잔여물도 제거합니다. 가드는 "리플레이 시간이 점프 지점 +5초를 지나면" 또는 60초 후 해제됩니다.
  채팅, ESC 메뉴, ReplayMod 자체 화면은 전혀 영향을 받지 않습니다.
- **리플레이 중 다른 모드의 컨테이너 화면은 더 이상 표시되지 않습니다(1.6 신규)**: 리플레이 중(연속 재생, 일시정지, 8x, 점프, 내보내기 포함)에는 GT 기계(ModularUI2), 상자, 배낭, EnderIO 도관 등 제3자 컨테이너 화면이 표시되지 않아 타임라인을 가리지 않습니다. ReplayMod 자체 화면, 채팅, ESC 메뉴는 영향을 받지 않으며 일반 플레이 동작도 동일합니다. `config/replaycompat.cfg`의 `suppressModularUiGuis`(MUI 패킷)와 `suppressReplayContainerGuis`(컨테이너 화면)를 `false`로 되돌릴 수 있습니다.
- **아주 긴 되감기는 메모리가 부족할 수 있습니다**: 되감기 시 ReplayMod가 월드를 재구축하고 녹화 처음부터 다시
  재생합니다(`doJump` 루프가 목표를 녹화 끝까지 밀어붙일 수 있으며, 75분 녹화를 통째로 재생해 37초 걸린 사례가
  있습니다). 5 GB에서는 OOM이 발생합니다. **6–16 GB**를 권장하며 긴 되감기 전에 클라이언트를 재시작하십시오.
- **리플레이 중 억제된 GT 기계 화면(ModularUI2)은 1.6부터 생성 전에 차단**되므로 `ModularUI: Failed to resize sub tree ...` 채팅이나 로그 NPE가 보통 나타나지 않습니다. `suppressModularUiGuis`를 `false`로 하면 다시 나타날 수 있습니다.
- **월드 로딩이 끝난 후 녹화를 시작하면 지형 / 플레이어 항목이 빠질 수 있음**: ReplayMod는 청크/플레이어가 처음 도착할 때만 기록합니다.
  *권장*: ReplayMod의 **AUTO_START_RECORDING(자동 녹화 시작)** 을 켜서 월드에 들어가자마자 녹화하십시오.
- **리플레이 중 "플레이어가 사라짐"은 보통 카메라 문제**(1인칭 또는 관전 중인 플레이어에 카메라가 붙어 있음)이며 엔티티 손실이 아닙니다. 자유 카메라로 확인하십시오.
- 더 완전한 알려진 문제는 [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md) 참조.

- **오래된 분할 리플레이는 뒷부분 지형이 없을 수 있음(1.7의 새 분할에서는 수정, 구 세그먼트는 복구 가능)**: 리플레이 센터에서 녹화를 `_0` / `_1`로 분할하면 1.6 이하에서 만들어진 뒷부분을 열 때 플레이어 주변 청크가 표시되지 않을 수 있습니다(밤하늘, 발밑에 지면 없음).
  원인은 분할 시 ReplayMod의 ReplayStudio가 월드 스냅샷을 **바닐라 1.7.10** 패킷 형식으로 다시 쓰기 때문입니다. GTNH의 ChunkAPI / EndlessIDs는 청크 패킷 형식을 확장하므로 클라이언트가 파싱에 실패해 해당 패킷을 버립니다.
  **1.7부터**: 새 분할과 중지→녹화 재개에서는 절단 스냅샷이 GTNH 지형 패킷(S21/S22/S23/S26)을 원본 그대로 보관해 뒷부분 첫머리에 원형대로 보충합니다. 바닐라 형식으로 다시 쓰지 않습니다. 녹화 크기와 메모리 사용량이 늘어나므로 `raw/`의 원본 녹화를 보관하십시오. 절단이 차원을 넘나들고 시작 차원을 알 수 없으면 안전을 위해 처리를 중단합니다. 분할 확인 대화상자(계속 / 취소 / 백업 후 계속 / 다시 표시 안 함)는 그대로 유지됩니다.
  **1.7 이전에 분할된 구 세그먼트**: 편집 화면에서 표준 `_1` 또는 그 이후 세그먼트를 선택하고 "从 raw 恢复旧分段地形（另存副本）"(raw에서 구 세그먼트 지형 복구, 사본으로 저장)를 클릭합니다. `raw/`에서 유일하게 일치하는 원본 녹화로 누락된 지형 패킷을 복구해 새로운 `-recovered.mcpr` 사본으로 저장하며 기존 파일은 덮어쓰지 않습니다. 일치하는 원본이 없으면 복구할 수 없고, 녹화 도중의 임의 절단도 고칠 수 없습니다. 복구한 사본을 재생할 때 처음에 열려는 모드 컨테이너 OpenGui는 위의 FML OpenGui 사전 가드가 막아 줍니다.
- **분할 후 뒷부분에서는 분할 전에 열었던 컨테이너 화면이 0초 시점에 겹칠 수 있습니다(2026-12-06 추가, 1.6 화면 억제로 해소)** — 스냅샷이 분할 전 ModularUI2 화면 상태(약 1.8만 패킷)를 t=0에 재생하지만, 1.6부터 리플레이 중 컨테이너 화면과 MUI2 OpenGui 패킷은 억제되므로 더 이상 겹치지 않습니다. 1.7부터는 리플레이가 활성 상태일 때 FML OpenGui 패킷(예: 배럴 화면)도 컨테이너 생성 전에 취소되므로, 블록 엔티티 데이터가 없는 구 사본이 NullPointerException을 일으켜 FML이 치명적 오류로 연결을 끊는 일도 없습니다. 이 가드는 `suppressModularUiGuis` / `suppressReplayContainerGuis` 설정과 무관합니다. 녹화 자체에는 영향이 없습니다.
- **1.7의 실기 검증 범위와 경계**: 새 기능은 alpha 테스트 빌드(0.1–0.4)에서 실기 확인했습니다. 정식 패키지 release1.7은 동일한 기능 코드로 구성됩니다(차이는 문구, 로그, 주석, 실험용 클래스 제거뿐). 일시정지/재개 및 순수 절단의 지형 스냅샷 경로, 차원을 넘나드는 절단의 중단 경로, 마커 없는 일반 저장, 장시간 녹화와 이상 저장 알림, 초장거리 되감기 시 메모리 사용은 1.7에서 별도로 재검증하지 않았습니다. 리플레이 시작 시 `Failed to get world for dimension ID: 0` 로그가 약 20줄 나타날 수 있으나 무해합니다.
- **리플레이 단축키(1.6 수정)**: GTNH(Controlling 포함)에서는 `KeyBinding.onTick`이 취소되어 `KeyBindingEventCallback`이 발동하지 않아 단발 ReplayMod 단축키(숫자패드, H 등)가 동작하지 않았습니다. 1.6에서 매 tick 보상과 포커스 보호를 추가해 숫자패드와 비충돌 키가 정상 동작합니다. 빨간 테두리의 충돌 키는 변경하지 않습니다. `enableReplayKeyEventFallback=false`로 보상을 끌 수 있습니다.
- **리플레이 중 Tinkers' Construct 제작소 화면을 열면 클라이언트가 충돌합니다(1.4에서 수정, 1.5에서 상자 없는 회귀 수정)** — 리플레이에는 컨테이너 관리 정보가 없어 `CraftingStationGui.drawChest`가 null `ChestLayout`을 참조해 NPE가 납니다(상류 TConstruct 결함). **1.4부터 렌더 진입점에 방어 가드**를 추가했지만, 1.4의 가드는 '인접 상자 없음'(레이아웃이 null인 정상 상태)에서도 배경 렌더링을 취소해 GUI가 투명해졌습니다. **1.5에서는 먼저 인접 상자 유무를 확인해 상자가 없으면 TConstruct 원래 로직에 맡기고, '상자 있음 + 레이아웃 누락'인 경우에만 재구성하거나 배경을 건너뜁니다**. 상자가 붙은 화면은 1.4와 동일합니다. *권장*: 1.5 이상.

## 빌드(선택, 소스에서 jar 재현)

자세한 내용은 [`docs/BUILDING.md`](docs/BUILDING.md). 필요:

- **JDK 8**(패치 레이어 컴파일), **JDK 25 + Gradle 9.4.1**(RFG로 디컴파일 베이스 `recompiled_minecraft-1.7.10.jar` 생성)
- 컴파일 의존성(**저장소에 포함되지 않음**): 공식 `replaymod-1.7.10-2.5.2.jar`, Forge 1.7.10 dev jar, launchwrapper, netty, gson, guava, asm, AE2 등
- 2단계: `tools/build.ps1` 로 패치 레이어 컴파일 → `tools/apply.ps1` 로 공식 jar에 주입

## 라이선스 및 크레딧

- 이 패치 레이어는 **MIT** 로 배포됩니다([`LICENSE`](LICENSE) 참조).
- **ReplayMod**(MIT, 원작자 **CrushedPixel**, **johni0702**) 기반입니다. 패치 jar에는 원본 `LICENSE.txt` 가 유지됩니다.
- 서드파티 고지는 [`NOTICE.md`](NOTICE.md), 업스트림과의 정확한 관계(대상 jar의 SHA-256 포함)는 [`UPSTREAM.md`](UPSTREAM.md) 참조.
- 아이디어 출처: 이 패치 레이어 방식은 [`replaymod-gtnh-compat`](https://github.com/Luoxueruoling/replaymod-gtnh-compat) 프로젝트의 탐구에서 영감을 받았습니다. 감사합니다.
