set -e; cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf obj out; mkdir -p obj/app obj/stub out/res/xml
javac -nowarn --release 8 -encoding utf8 -cp $J -d obj/stub stub/android/service/quicksettings/TileService.java
javac -Xlint:none --release 8 -encoding utf8 -cp $J:obj/stub -d obj/app src/br/luan/coletas/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex obj/app
aapt package -f -M AndroidManifest.xml -S res -I $J -F out/u.apk
(cd out && unzip -q -o u.apk res/xml/acesso.xml && python3 -I ../patch.py res/xml/acesso.xml && aapt remove u.apk res/xml/acesso.xml && aapt add u.apk res/xml/acesso.xml classes.dex) >/dev/null
zipalign -f 4 out/u.apk out/a.apk
[ -f k.jks ] || keytool -genkeypair -keystore k.jks -storepass "$(cat segredo.txt)" -keypass "$(cat segredo.txt)" -alias k -keyalg RSA -keysize 2048 -validity 9000 -dname CN=Coletas
apksigner sign --ks k.jks --ks-pass file:segredo.txt --out entrega/Coletas.apk out/a.apk
apksigner verify entrega/Coletas.apk && echo ASSINADO
aapt dump xmltree entrega/Coletas.apk res/xml/acesso.xml | grep -i 0101060f
ls -l entrega
