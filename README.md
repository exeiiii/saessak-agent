# 새싹 에이전트 (실제 동작 APK)

- 패키지: `com.exe.agentapp`, 버전 1.2 (versionCode 3), minSdk 26, targetSdk 34
- APK: `saessak-agent.apk` (약 33KB)
- 빌드: Gradle 없이 JDK 17(Temurin) + Android build-tools 34 수동 파이프라인
  (`aapt2 → javac → d8 → zipalign → apksigner`). 재빌드는 `./build.sh`.
- 도구 출처: Eclipse Temurin(체크섬 검증), dl.google.com 공식 저장소(SHA-1 검증).

## 실제 동작 기능
- 명령 입력 실행: "네이버 열어줘" 등 포털(네이버/구글/유튜브/다음/쿠팡/깃허브) Intent 열기
- URL 직접 입력 열기
- 설치된 앱 이름으로 실제 실행 (예: "드로이드포드 열어줘" → me.hyunseob.droidpod)
- 글쓰기: 제목·본문 → 공유 인텐트(대상 앱에서 게시 확정) / 클립보드 복사
- 카메라·사진·동영상·파일 첨부 (v1.1): 시스템 카메라로 사진/동영상 촬영, 갤러리에서 사진·동영상 다중 선택, 파일(문서 등) 다중 선택, 미리보기·파일명·크기·타입 표시, 첨부만 공유 / 글쓰기에 첨부해 공유 (ACTION_SEND·SEND_MULTIPLE). 카메라 권한 직접 요청 없이 인텐트 사용, 자체 SharedFileProvider로 촬영 결과·공유 권한 처리
- 접근성 서비스: 뒤로/홈 전역 동작, 화면 텍스트 읽기(비밀번호 필드 제외), 설정 화면 이동 버튼
- 실행 로그 표시
- 앱 내 업데이트 (v1.2): '업데이트 확인' 버튼이 GitHub 저장소의 version.json을 조회해 새 버전이면 APK(base64)를 받아 SHA-256 검증 후 설치 화면을 연다. 저장소: https://github.com/exeiiii/saessak-agent

## 안전
- 비밀번호·인증번호 입력받지 않음, 결제·삭제 자동 실행 없음
- 게시는 공유 대상 앱에서 사용자가 확정

## 오픈소스 고지
- DroidPod — MIT License © HyunSeob (https://github.com/HyunSeob/droidpod)
- 3D 생명체 원본 Critter — Blender Studio / Blender Foundation, CC BY 4.0
- Eigen, Public Suffix List — Mozilla Public License 2.0

## 설치
APK 파일을 폰에서 열어 설치. "출처를 알 수 없는 앱" 허용이 필요할 수 있음.
접근성 기능은 설정 > 접근성 > "새싹 에이전트 접근성"을 켜야 동작.
