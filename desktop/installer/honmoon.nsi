; Linux-buildable Windows installer (same install as ytm-rs.iss, for when CI can't run).
;   makensis -DEXE=<ytm-rs.exe> -DWEBVIEW2_DLL=<WebView2Loader.dll> -DOUT=<Honmoon-Windows.exe> installer/honmoon.nsi
Unicode true
Name "Honmoon"
OutFile "${OUT}"
InstallDir "$LOCALAPPDATA\Programs\Honmoon"
RequestExecutionLevel user
SilentInstall silent
SetCompressor /SOLID lzma
Icon "..\assets\icon\icon.ico"
AutoCloseWindow true
Page instfiles

Section
  SetOutPath $INSTDIR
  File /oname=Honmoon.exe "${EXE}"
  File /oname=WebView2Loader.dll "${WEBVIEW2_DLL}"
  File "..\LICENSE"
  WriteUninstaller "$INSTDIR\uninstall.exe"
  CreateShortcut "$SMPROGRAMS\Honmoon.lnk" "$INSTDIR\Honmoon.exe"
  CreateShortcut "$DESKTOP\Honmoon.lnk" "$INSTDIR\Honmoon.exe"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Honmoon" "DisplayName" "Honmoon"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Honmoon" "UninstallString" '"$INSTDIR\uninstall.exe"'
  Exec "$INSTDIR\Honmoon.exe"
SectionEnd

Section Uninstall
  Delete "$INSTDIR\Honmoon.exe"
  Delete "$INSTDIR\WebView2Loader.dll"
  Delete "$INSTDIR\LICENSE"
  Delete "$INSTDIR\uninstall.exe"
  RMDir "$INSTDIR"
  Delete "$SMPROGRAMS\Honmoon.lnk"
  Delete "$DESKTOP\Honmoon.lnk"
  DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Honmoon"
SectionEnd
