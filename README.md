# Luma

Telecomandă pentru o lampă Zhi Guang, cu interfață în română și un buton în Setări rapide. Android 12 sau mai nou. Funcționează local, fără internet, cont sau serviciu permanent.

## Prima utilizare

1. Activează Bluetooth, deschide Luma și apasă **Permite Bluetooth**. Acordă acces la dispozitivele din apropiere. Nu căuta lampa în meniul Bluetooth al telefonului.
2. Apropie telefonul de lampă. Lasă alimentate doar lămpile pe care vrei să le asociezi. Începe cu **Zhijia v2**.
3. Oprește lampa de la întrerupător 5 secunde. Repornește alimentarea și apasă imediat **Asociază**, în primele secunde. Un scurt semnal luminos poate indica asocierea.
4. Încearcă **OFF**, apoi **ON**. Dacă lampa nu răspunde, selectează pe rând **Zhimei v2**, **Zhijia v1** și **Zhijia v0**. Repetă ciclul de alimentare pentru fiecare. Intervalul de asociere depinde de model. Păstrează profilul care funcționează.
5. Apasă **Adaugă Luma în Setări rapide** și confirmă în Android 13+. Alternativ, editează manual panoul de Setări rapide și mută becul Luma lângă Wi-Fi. Închide aplicația din Recente și testează două apăsări succesive, așteptând terminarea fiecărei transmisii.

Butonul Power și tile-ul alternează ON/OFF. Prima apăsare trimite ON. Este afișată ultima comandă transmisă pentru profilul ales. Lampa nu confirmă recepția. Dacă folosești telecomanda fizică, resincronizează prin ON sau OFF explicit. Nu șterge datele aplicației dacă vrei să păstrezi ID-ul asociat.

## Implementare

- MainActivity și LumaTile folosesc același Controller în procesul aplicației. TileService poate porni procesul la cererea sistemului. SharedPreferences păstrează ID-ul aleator de 16 biți, profilul, contoarele și ultima comandă. Grupul este 0.
- Protocol codifică PAIR, ON și OFF în date BLE de producător (tip 0xFF). Primii doi octeți formează identificatorul companiei în ordine little-endian. Android gestionează indicatorii BLE. Nu se deschide o conexiune GATT.
- Controller solicită emisie la latență mică timp de 600 ms la asociere și 500 ms la comenzi. Android limitează emisia la o secundă chiar dacă se închide interfața. Un timeout de 4 secunde tratează lipsa răspunsului de la Android.
- Permisiunile Bluetooth sunt ADVERTISE pentru emisie și CONNECT pentru starea adaptorului. Fără scanare sau localizare.

## Dezvoltare pe Windows

JDK 21, Android SDK 35 cu Build Tools 34.0.0 și Platform Tools, Gradle Wrapper 8.9, AGP 8.7.3, Kotlin 2.0.21. Configurează JAVA_HOME și ANDROID_HOME. Activează depanarea USB și autorizează PC-ul pe telefon.

~~~powershell
.\deploy.ps1 -BuildOnly
.\deploy.ps1
.\deploy.ps1 -Offline -Serial SERIAL_ADB
.\gradlew.bat :app:lintDebug
& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -s Luma AndroidRuntime
~~~

Scriptul rulează testele, compilează și verifică semnătura debug. Fără -BuildOnly listează dispozitivele, instalează cu adb install -r și lansează ro.aurasj.luma. Pentru mai multe dispozitive alege seria afișată de adb devices -l. Modul offline presupune că distribuția Gradle și dependențele sunt în cache. APK-ul este în app/build/outputs/apk/debug/app-debug.apk. Cheile de producție Buzunar nu sunt utilizate.

## Referințe

Codificatoare adaptate din [BLE-ADV-for-Humans](https://github.com/geethut-stack/BLE-ADV-for-Humans) și [ha-ble-adv](https://github.com/NicoIIT/ha-ble-adv). Cele patru teste JUnit compară 12 cadre cu rezultatele implementării Kotlin de referință, inclusiv trecerea contorului prin zero. Aceste teste nu confirmă compatibilitatea fizică a lămpii. [Atribuiri MIT incluse în APK](app/src/main/assets/THIRD_PARTY_LICENSES.txt).
