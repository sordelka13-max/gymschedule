package com.gymschedule.app;

final class Examples {
    static final String GYM =
            "# ПРИМЕР: виджет зала. Меняйте числа и цвета, затем жмите «Проверить».\n" +
            "data gym\n" +
            "canvas 360 460\n" +
            "bg #0E0F15 #2D3447 28 stroke=#22FFFFFF\n" +
            "\n" +
            "text 24 20 \"✦ MY GYM ✦\" size=22 color=accent bold\n" +
            "text 24 50 \"{schedule}  ·  {dow}\" size=10 color=dim\n" +
            "\n" +
            "rect 18 76 324 104 fill=#1AFFFFFF r=20 stroke=#22FFFFFF\n" +
            "text 36 90 \"ДО ТРЕНИРОВКИ\" size=10 color=dim bold\n" +
            "text 36 108 \"{days}\" size=34 color=accent bold w=200\n" +
            "text 36 154 \"{emoji} {subtitle}\" size=13 bold w=200\n" +
            "ring 290 128 32 fraction=frac color=accent sw=8 text=\"{daysnum}\" size=24\n" +
            "\n" +
            "for i 1 7\n" +
            "  set x = 22+(i-1)*47\n" +
            "  if wn[i] == 1\n" +
            "    rect x 196 40 32 fill=accent r=11\n" +
            "    text x 203 \"{wd[i]}\" size=13 color=#101218 bold align=center w=40\n" +
            "  else\n" +
            "    if wk[i] == 1\n" +
            "      rect x 196 40 32 fill=#26FFFFFF r=11\n" +
            "      text x 203 \"{wd[i]}\" size=13 bold align=center w=40\n" +
            "    else\n" +
            "      text x 203 \"{wd[i]}\" size=13 color=dim align=center w=40\n" +
            "    endif\n" +
            "  endif\n" +
            "endfor\n" +
            "\n" +
            "text 24 248 \"{emoji} {title}\" size=20 bold\n" +
            "text 24 276 \"{subtitle}  ·  {count} упр.\" size=10 color=dim\n" +
            "rect 18 298 324 140 fill=#14FFFFFF r=18\n" +
            "for i 1 5\n" +
            "  if count >= i\n" +
            "    set y = 308+(i-1)*26\n" +
            "    text 34 y \"{i}\" size=13 color=accent bold w=20\n" +
            "    text 58 y \"{ex[i]}\" size=13 w=270\n" +
            "  endif\n" +
            "endfor\n" +
            "\n";

    static final String SCHOOL =
            "# ПРИМЕР: компактный виджет уроков (как на видео). data school — данные из расписания уроков.\n" +
            "data school\n" +
            "canvas 360 170\n" +
            "bg #000000 #000000 26 stroke=#22FFFFFF\n" +
            "\n" +
            "text 20 34 \"каб. {room}\" size=11 color=dim\n" +
            "text 84 34 \"УРОК {num}\" size=11 color=accent bold\n" +
            "text 20 54 \"📖 {lesson}\" size=24 bold w=170\n" +
            "\n" +
            "ring 44 126 22 fraction=frac color=accent sw=6 text=\"{left}\" size=17\n" +
            "text 78 106 \"Далее:\" size=10 color=dim\n" +
            "text 78 124 \"{next}\" size=12 bold w=110\n" +
            "\n" +
            "for i 1 7\n" +
            "  if n >= i\n" +
            "    set y = 14+(i-1)*22\n" +
            "    if st[i] == \"cur\"\n" +
            "      text 210 y \"{i}.  {l[i]}\" size=13 color=accent bold w=140\n" +
            "    else\n" +
            "      if st[i] == \"done\"\n" +
            "        text 210 y \"{i}.  {l[i]}\" size=13 color=dim w=140\n" +
            "      else\n" +
            "        text 210 y \"{i}.  {l[i]}\" size=13 w=140\n" +
            "      endif\n" +
            "    endif\n" +
            "  endif\n" +
            "endfor\n" +
            "\n";

    static final String HELP =
            "ШАБЛОН ВИДЖЕТА — список команд, по одной в строке.\n" +
            "Строка, начинающаяся с #, — комментарий.\n" +
            "\n" +
            "КОМАНДЫ\n" +
            "data gym | school\n" +
            "    какие данные подставлять (зал или уроки)\n" +
            "canvas W H\n" +
            "    размер холста (по умолчанию 360 360)\n" +
            "bg цвет [цвет2] [скругление] stroke=цвет\n" +
            "    фон. Два цвета = градиент сверху вниз\n" +
            "rect X Y W H fill= fill2= stroke= sw= r=\n" +
            "    прямоугольник (r — скругление)\n" +
            "circle CX CY R fill= stroke= sw=\n" +
            "line X1 Y1 X2 Y2 color= sw=\n" +
            "text X Y \"текст\" size= color= align=left|center|right w= bold\n" +
            "    w — ширина: длинный текст обрежется с «…»\n" +
            "ring CX CY R fraction= color= track= sw= text=\"\" size=\n" +
            "    кольцо-прогресс (fraction от 0 до 1)\n" +
            "bar X Y W H fraction= color= track=\n" +
            "    полоска-прогресс\n" +
            "set имя = выражение\n" +
            "for i 1 6 ... endfor\n" +
            "if A == B ... else ... endif\n" +
            "    сравнения: == != < > <= >=\n" +
            "\n" +
            "ЦВЕТА\n" +
            "accent, main, dim, white, black, red, green, blue, yellow, orange, pink, purple, cyan, gray, #RRGGBB, #AARRGGBB.\n" +
            "accent@40 — цвет с прозрачностью 40%.\n" +
            "\n" +
            "ЧИСЛА\n" +
            "Можно писать выражением: 20+i*30, (i-1)*47, frac*100.\n" +
            "\n" +
            "ТЕКСТ\n" +
            "В тексте можно вставлять {имя} или {имя[i]}.\n" +
            "\n" +
            "ПЕРЕМЕННЫЕ (всегда)\n" +
            "time, date, dow, dowshort, hour, minute, schedule\n" +
            "\n" +
            "ПЕРЕМЕННЫЕ data gym\n" +
            "title, subtitle, emoji, dayname, dayshort, days (текст «2 дня»), daysnum (число), count, frac, ex[1]..ex[12]\n" +
            "Неделя (1=ПН ... 7=ВС): wd[i] — буква, wk[i] — 1 если есть тренировка, wn[i] — 1 если она ближайшая, wt[i] — название\n" +
            "\n" +
            "ПЕРЕМЕННЫЕ data school\n" +
            "day, n (число уроков), lesson, lessonfull, room, num, left (минут), frac, status, next, nextroom, iscur\n" +
            "Списки (1..12): l[i] короткое название, lf[i] полное, t[i] время, r[i] кабинет, st[i] — cur / next / done / todo\n" +
            "\n";
}
