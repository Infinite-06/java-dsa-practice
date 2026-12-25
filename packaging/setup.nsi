Unicode true
!include "MUI2.nsh"
!include "x64.nsh"
!include "FileFunc.nsh"
!include "LogicLib.nsh"
!define Title "ALG"
!define RegKey "Software\Microsoft\Windows\CurrentVersion\Uninstall\ALG.JavaPractice"
Name "${Title}"
Caption "${Title}  1.6.5  安装向导"
BrandingText "ALG"
OutFile "ALG-Setup-1.6.5-x64.exe"
InstallDir "$LOCALAPPDATA\Programs\ALG"
InstallDirRegKey HKCU "${RegKey}" "InstallLocation"
RequestExecutionLevel user
ManifestDPIAware true
SetCompressor /SOLID lzma
SetCompressorDictSize 32
SetDatablockOptimize on
ShowInstDetails nevershow
ShowUninstDetails nevershow
VIProductVersion "1.6.5.0"
VIAddVersionKey "ProductName" "${Title}"
VIAddVersionKey "FileDescription" "ALG 离线安装程序"
VIAddVersionKey "LegalCopyright" "ALG"
VIAddVersionKey "FileVersion" "1.6.5"
VIAddVersionKey "ProductVersion" "1.6.5"
!define MUI_ICON "practice.ico"
!define MUI_UNICON "practice.ico"
!define MUI_ABORTWARNING
!define MUI_WELCOMEPAGE_TITLE "安装 ALG"
!define MUI_WELCOMEPAGE_TEXT "Windows x64$\r$\n$\r$\n50 道编程题、109 道单选题，支持计时模拟考试。$\r$\n$\r$\n内置 Java 编译器、类型提示和快捷键。安装后可以离线编辑、运行与评分。$\r$\n$\r$\n仅为当前用户安装。重新安装将保留原有练习数据。"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_TITLE "安装完成"
!define MUI_FINISHPAGE_TEXT "从桌面或开始菜单打开 ALG。$\r$\n$\r$\n选题后点击「内置作答」，按 F5 保存并运行程序。"
!define MUI_FINISHPAGE_RUN "$INSTDIR\${Title}.exe"
!define MUI_FINISHPAGE_RUN_TEXT "立即开始练习"
!insertmacro MUI_PAGE_FINISH
!define MUI_UNCONFIRMPAGE_TEXT_TOP "将卸载 ALG 和随附的 Java 环境。$\r$\n个人作答、成绩及考试记录保留在原安装目录中。"
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "SimpChinese"
Var ExtractOnly
Function .onInit
    ${IfNot} ${RunningX64}
        MessageBox MB_ICONSTOP "此版本需要 Windows x64。"
        Abort
    ${EndIf}
    SetShellVarContext current
    StrCpy $ExtractOnly "0"
    ${GetParameters} $0
    ClearErrors
    ${GetOptions} $0 "/EXTRACTONLY" $1
    IfErrors ready
    StrCpy $ExtractOnly "1"
    ready:
FunctionEnd

!macro CheckClosed
    IfFileExists "$INSTDIR\${Title}.exe" 0 closed
    ClearErrors
    FileOpen $0 "$INSTDIR\${Title}.exe" a
    IfErrors busy
    FileClose $0
    Goto closed
    busy:
    MessageBox MB_ICONSTOP|MB_OK "请先关闭 ALG，再重试。" /SD IDOK
    SetErrorLevel 3
    Abort
    closed:
!macroend
Function un.onInit
    SetShellVarContext current
    !insertmacro CheckClosed
FunctionEnd

Section "ALG"
    !insertmacro CheckClosed
    ClearErrors
    SetOutPath "$INSTDIR"
    File /r "image\${Title}\*.*"
    IfErrors failed
    ${If} $ExtractOnly == "1"
        Goto ready
    ${EndIf}
    WriteUninstaller "$INSTDIR\Uninstall.exe"
    CreateShortcut "$DESKTOP\${Title}.lnk" "$INSTDIR\${Title}.exe"
    CreateShortcut "$SMPROGRAMS\${Title}.lnk" "$INSTDIR\${Title}.exe"
    WriteRegStr HKCU "${RegKey}" "DisplayName" "ALG"
    WriteRegStr HKCU "${RegKey}" "DisplayVersion" "1.6.5"
    WriteRegStr HKCU "${RegKey}" "DisplayIcon" "$INSTDIR\${Title}.exe"
    WriteRegStr HKCU "${RegKey}" "InstallLocation" "$INSTDIR"
    WriteRegStr HKCU "${RegKey}" "UninstallString" '$\"$INSTDIR\Uninstall.exe$\"'
    WriteRegDWORD HKCU "${RegKey}" "NoModify" 1
    WriteRegDWORD HKCU "${RegKey}" "NoRepair" 1
    Goto ready
    failed:
    SetErrorLevel 2
    Abort "安装失败，请检查磁盘空间和写入权限。"
    ready:
SectionEnd

Section "Uninstall"
    Delete "$DESKTOP\${Title}.lnk"
    Delete "$SMPROGRAMS\${Title}.lnk"
    DeleteRegKey HKCU "${RegKey}"
    !include "uninstall-files.nsh"
    Delete "$INSTDIR\Uninstall.exe"
    RMDir "$INSTDIR"
SectionEnd
