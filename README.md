# Luma

Telecomandă pentru o lampă Zhi Guang cu protocolul Zhijia v0, cu interfață în română și un buton în Setări rapide. Android 12 sau mai nou. Funcționează local, fără internet, cont sau serviciu permanent.

## Prima utilizare

1. Activează Bluetooth, deschide Luma și apasă **Permite Bluetooth**. Acordă acces la dispozitivele din apropiere. Nu căuta lampa în meniul Bluetooth al telefonului.
2. Apropie telefonul de lampă. Lasă alimentate doar lămpile pe care vrei să le asociezi.
3. Oprește lampa de la întrerupător 5 secunde. Repornește alimentarea și apasă imediat **Asociază**, în primele secunde. Un scurt semnal luminos poate indica asocierea.
4. Încearcă **OFF**, apoi **ON**. Dacă lampa nu răspunde, apropie telefonul și repetă asocierea imediat după repornirea alimentării.
5. Apasă **Adaugă Luma în Setări rapide** și confirmă în Android 13+. Alternativ, editează manual panoul de Setări rapide și mută becul Luma lângă Wi-Fi. Închide aplicația din Recente și testează două apăsări succesive, așteptând terminarea fiecărei transmisii.

După ce Android semnalează că Luma este în Setări rapide, butonul de adăugare dispare. Dacă ai adăugat Luma înainte de actualizare, deschide panoul până vezi pictograma. Dacă o elimini, butonul reapare în aplicație.

Butonul Power și tile-ul alternează ON/OFF. Prima apăsare trimite ON. Subtitlul din Setări rapide arată doar ON sau OFF, după ultima comandă transmisă. Înainte de prima comandă este gol. Lampa nu confirmă recepția. Dacă folosești telecomanda fizică, resincronizează prin ON sau OFF explicit. Nu șterge datele aplicației dacă vrei să păstrezi ID-ul asociat.

## Comenzi opționale prin Gemini

### Test cu un singur APK (0.4.0)

`.\deploy.ps1 -Offline` instalează doar Luma. Aplicația are două aliasuri Android care apar ca pictograme separate, **Bec Aprins** și **Bec Stins**. Spune „Deschide aplicația Bec Aprins”, apoi „Deschide aplicația Bec Stins”. Deschiderea pictogramei Luma afișează telecomanda.

Pentru a distinge aliasurile de lansatoarele auxiliare, urmărește în logcat eticheta Luma. Intrările LightOn și LightOff identifică aliasurile, iar CommandActivity identifică lansatoarele auxiliare. Jurnalul arată ce a deschis Android, fără a confirma reacția becului.

### Varianta cu aplicații auxiliare

Pentru instalarea cu lansatoare separate folosește `.\deploy.ps1 -Offline -Voice`. Scriptul instalează întâi Luma, apoi două aplicații mici, **Luma ON** și **Luma OFF**, cu aceeași semnătură. Fără `-Voice` scriptul actualizează doar aplicația principală și lasă lansatoarele deja instalate pe telefon.

1. Verifică întâi ON și OFF în Luma. Lasă Bluetooth activ.
2. Cu telefonul deblocat, pornește Gemini și spune „Deschide aplicația Luma ON” sau „Deschide aplicația Luma OFF”. În engleză încearcă „Open Luma ON” și „Open Luma OFF”.
3. Dacă Gemini deschide doar Luma, încearcă pictogramele separate din lista de aplicații. Așa poți verifica transmisia independent de recunoașterea numelor de către Gemini.

Fiecare pictogramă lansează o singură comandă explicită și se închide automat. Orice aplicație care poate lansa pictograma poate declanșa acea comandă. Activitatea internă de control cere o permisiune de tip signature și acceptă numai ON și OFF. Aplicațiile auxiliare nu folosesc microfonul, internetul sau Bluetooth. Recunoașterea numelor depinde de asistent și de limba selectată.

## Implementare

- MainActivity și LumaTile folosesc același Controller în procesul aplicației. TileService poate porni procesul la cererea sistemului. SharedPreferences păstrează ID-ul aleator de 16 biți, contorul Zhijia v0 și ultima comandă. Grupul este 0.
- ZhijiaV0 codifică PAIR, ON și OFF în date BLE de producător (tip 0xFF). Primii doi octeți formează identificatorul companiei în ordine little-endian. Android gestionează indicatorii BLE. Nu se deschide o conexiune GATT.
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

Codificatoare adaptate din [BLE-ADV-for-Humans](https://github.com/geethut-stack/BLE-ADV-for-Humans) și [ha-ble-adv](https://github.com/NicoIIT/ha-ble-adv). Testul JUnit compară cele trei cadre Zhijia v0 cu rezultatele implementării Kotlin de referință, inclusiv trecerea contorului prin zero. Asocierea, controlul prin Zhijia v0 și butonul din Setări rapide au fost confirmate pe Samsung Galaxy A53 în versiunea 0.1.0. [Atribuiri MIT incluse în APK](app/src/main/assets/THIRD_PARTY_LICENSES.txt).
