B="/c/Program Files/Blender Foundation/Blender 5.3/blender.exe"
cd /c/Users/rp094/OneDrive/Desktop/song/ref/blender
for i in $(seq 0 11); do
  [ -f frames/f$i.png ] && continue
  m=$(python -c "print(round($i/11,4))")
  "$B" -b -P fur.py -- $m "C:/Users/rp094/OneDrive/Desktop/song/ref/blender/frames/f$i.png" 4096 >/dev/null 2>&1
  date +%s > frames/last.txt
done
echo done > frames/ALLDONE
