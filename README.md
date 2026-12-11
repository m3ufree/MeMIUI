# MeMIUI

Прошивка (GSI) в стиле MIUI с сервисами Google для AEmulator и Treble-устройств (arm64, a/b).

## Состав
- `MiStyleLauncher.apk` — лаунчер в стиле MIUI (страничная сетка 4×5 без меню приложений, оранжевый акцент, точки-индикаторы страниц, пилюля поиска Google)
- `launcher/` — исходники лаунчера (чистый Android SDK, без зависимостей)
- `MiStyleGSI-v1.0-arm64-ab-gapps.7z` — образ одним файлом (Android 12 + GApps: Play Маркет, Play Services) с вшитым лаунчером, MIUI-стиль boot-анимацией и брендингом (Git LFS). Части `.part-01…10` — запасной вариант, если LFS недоступен по квоте

## Склейка образа (только для запасных частей)
```bash
cat MiStyleGSI-v1.0-arm64-ab-gapps.7z.part-* > MiStyleGSI-v1.0-arm64-ab-gapps.7z
```
На Windows:
```powershell
Get-Content MiStyleGSI-v1.0-arm64-ab-gapps.7z.part-* -Encoding Byte -Raw | Set-Content MiStyleGSI-v1.0-arm64-ab-gapps.7z -Encoding Byte
```

## Проверка
SHA-256: `37ef073ece607d6b760e8b47b493cd1bc829706234243096683a71af5418ccb0` (см. `MiStyleGSI-v1.0-arm64-ab-gapps.7z.sha256`)

## Установка (AEmulator)
1. Скачайте все части, склейте архив
2. AEmulator → «Добавить прошивку» → выберите `.7z`
3. «Запустить» — первая загрузка дольше обычной

## Сборка лаунчера
Нужны JDK 17, Android SDK (build-tools 34, platform 34):
```bash
aapt2 compile --dir launcher/res -o res.zip
aapt2 link -o unsigned.apk -I $SDK/platforms/android-34/android.jar --manifest launcher/AndroidManifest.xml res.zip
javac -source 11 -target 11 -cp $SDK/platforms/android-34/android.jar -d classes launcher/java/com/mistyle/launcher/*.java
d8 --release --lib $SDK/platforms/android-34/android.jar --output dexout classes/com/mistyle/launcher/*.class
zip -j unsigned.apk dexout/classes.dex && zipalign -f 4 unsigned.apk aligned.apk
apksigner sign --ks <keystore> --out MiStyleLauncher.apk aligned.apk
```
