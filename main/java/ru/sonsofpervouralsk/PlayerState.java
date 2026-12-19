package ru.sonsofpervouralsk;

/** Серверное состояние игрока (в памяти, не переживает перезапуск сервера). */
public final class PlayerState {
    public Role role;
    /** Игрок явно вышел из игры: не мешает старту раунда и не участвует в механиках. */
    public boolean optedOut;
    public float drunk;
    /** Шкала "Жара". */
    public float pressure;
    public int smoke;
    public int smokePuffs;
    /** Сколько тиков ещё действует Зопка. */
    public int zopka;
    public int sleep;
    public int vomit;
    /** Сколько ещё "залпов" рвоты осталось. */
    public int vomitStream;
    public int abilityCd;
    public int doom = -1;
    public int vomitTimer = 100;
    public double stoveDist = Double.MAX_VALUE;
    /** Ближайшая печка, с которой у игрока есть прямой контакт. */
    public StoveKey stoveKey;
    public boolean wasDead;

    public void resetBars() {
        drunk = 0;
        pressure = 0;
        smoke = 0;
        smokePuffs = 0;
        zopka = 0;
        sleep = 0;
        vomit = 0;
        vomitStream = 0;
        doom = -1;
        stoveDist = Double.MAX_VALUE;
        stoveKey = null;
    }

    /** Опьянение с учётом сигарет. */
    public float effectiveDrunk() {
        return Math.min(100f, drunk * (smoke > 0 ? Balance.SMOKE_MULT : 1f));
    }
}
