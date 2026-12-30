#!/data/data/com.termux/files/usr/bin/bash
set -e
IMG="$1"
if [ -z "$IMG" ] || [ ! -f "$IMG" ]; then
  echo "Uso: ./trocar-icone.sh /caminho/da/foto.png"
  echo "Ex.: ./trocar-icone.sh ~/storage/downloads/minha-foto.png"
  exit 1
fi
mkdir -p app/src/main/res/drawable-nodpi
cp "$IMG" app/src/main/res/drawable-nodpi/ic_nover_custom.png
sed -i 's|android:icon="@drawable/ic_nover_lavender"|android:icon="@drawable/ic_nover_custom"|g' app/src/main/AndroidManifest.xml
echo "Foto definida como icone REAL do app!"
echo "Agora rode: git add . && git commit -m 'Trocar icone do app' && git push"
