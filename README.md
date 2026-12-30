# Xhamia IKRA - Wear OS

## Få APK utan datorprogram (GitHub)
1. Skapa konto på github.com, skapa nytt repository (privat går bra).
2. Ladda upp alla filer i denna mapp till repositoryt.
3. Gå till fliken Actions > Build APK > Run workflow.
4. När den är klar: ladda ner artifact XhamiaIKRA-APK. Inuti finns app-debug.apk.

## Eller Android Studio
Öppna mappen i Android Studio, vänta på Sync, välj Build > Build APK(s).

## Installera på Samsung Galaxy Watch Ultra
Enklast: installera appen "Wear Installer 2" på mobilen, följ guiden för trådlös felsökning på klockan, välj app-debug.apk.
Alternativ: klocka Inställningar > Om klockan > Programvaruinformation, tryck 7 gånger på Programvaruversion. Sedan Utvecklaralternativ > ADB-felsökning + Felsök via Wi-Fi. På dator: adb connect IP:PORT, adb install app-debug.apk.

I appen: svep vänster/höger för sidor. Långtryck byter språk shqip/svenska/arabiska.
